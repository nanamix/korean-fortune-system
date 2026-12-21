#!/usr/bin/python3
"""Lenovo pull deployment. Only run the locally installed copy."""
import fcntl
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys

REPO = 'nanamix/korean-fortune-system'
ROOT = Path.home() / 'services/saju-20261219'
CONFIG = ROOT / 'docker/lenovo.yml'
IMAGE = 'ghcr.io/' + REPO + '@'
HEALTH = 'http://127.0.0.1:18080/actuator/health'


def run(*args, timeout=45):
    return subprocess.check_output(args, text=True, timeout=timeout).strip()


def api(path, *args):
    return json.loads(run('gh', 'api', 'repos/' + REPO + '/' + path, *args))


def check(ok, message):
    if not ok:
        raise RuntimeError(message)


def candidate():
    data = api('actions/workflows/ci.yml/runs?branch=main&status=in_progress&per_page=10')
    for item in data['workflow_runs']:
        if (item['event'] not in ('push', 'workflow_dispatch') or
                item['head_branch'] != 'main' or item['head_repository']['full_name'] != REPO):
            continue
        sha = item['head_sha']
        rid = item['id']
        attempt = item['run_attempt']
        jobs = api(f'actions/runs/{rid}/attempts/{attempt}/jobs')['jobs']
        passed = {job['name'] for job in jobs if job['conclusion'] == 'success'}
        if not {'Build & Test', 'Docker Build & Push'} <= passed:
            continue
        for job in jobs:
            match = re.fullmatch(r'Lenovo (sha256:[0-9a-f]{64})', job['name'])
            if (match and job['status'] == 'in_progress' and
                    any(s['name'] == 'Wait for Lenovo' and s['status'] == 'in_progress'
                        for s in job.get('steps', [])) and
                    api('git/ref/heads/main')['object']['sha'] == sha):
                return sha, IMAGE + match[1], f'lenovo/{rid}/{attempt}'


def healthy():
    check(run('docker', 'inspect', '-f', '{{.State.Health.Status}}', 'saju-app-1') == 'healthy',
          'Docker health failed')
    check(json.loads(run('curl', '-fsS', '--max-time', '6', HEALTH))['status'] == 'UP',
          'Actuator health failed')


def configured():
    config = json.loads(run('docker', 'compose', 'config', '--format', 'json'))
    app = config['services']['app']
    check(config['name'] == 'saju' and len(app['ports']) == 1 and
          app['ports'][0]['host_ip'] == '127.0.0.1' and app['ports'][0]['published'] == '18080'
          and 'pg' in app['depends_on'], 'Unexpected production layout')
    return app['image']


def apply(content, image):
    tmp = CONFIG.with_suffix('.next')
    tmp.write_text(content)
    tmp.replace(CONFIG)
    check(configured() == image, 'Image override mismatch')
    run('docker', 'compose', 'up', '-d', '--no-deps', '--no-build', '--pull', 'never',
        '--wait', '--wait-timeout', '180', 'app', timeout=220)
    check(run('docker', 'inspect', '-f', '{{.Image}}', 'saju-app-1') ==
          run('docker', 'image', 'inspect', '-f', '{{.Id}}', image), 'Image ID mismatch')
    healthy()


def atomic_write(path, text):
    tmp = path.with_suffix(path.suffix + '.tmp')
    tmp.write_text(text)
    tmp.replace(path)


def checksum(text):
    return hashlib.sha256(text.encode()).hexdigest()


def recover():
    pending = CONFIG.with_suffix('.pending')
    if not pending.exists():
        return
    record = json.loads(pending.read_text())
    before = CONFIG.with_suffix('.previous').read_text()
    check(checksum(before) == record['before'], 'Rollback backup changed')
    check(checksum(CONFIG.read_text()) in (record['before'], record['after']),
          'Compose changed outside deployment, manual review required')
    print('Restoring previous image', flush=True)
    apply(before, record['image'])
    pending.unlink()


def deploy(request):
    sha, image, context = request
    old = configured()
    healthy()
    check(run('docker', 'inspect', '-f', '{{.Config.Image}}', 'saju-app-1') == old, 'Image drift')
    if old == image:
        return
    before = CONFIG.read_text()
    line = '    image: ' + old + '\n'
    check(before.count(line) == 1, 'Unexpected image declaration')
    run('docker', 'pull', image, timeout=240)
    revision = run('docker', 'image', 'inspect', '-f',
                   '{{index .Config.Labels "org.opencontainers.image.revision"}}', image)
    check(revision == sha, 'Revision mismatch')
    check(candidate() == request and CONFIG.read_text() == before, 'Stale deployment')
    after = before.replace(line, '    image: ' + image + '\n')
    pending = CONFIG.with_suffix('.pending')
    check(not pending.exists(), 'Unfinished deployment')
    atomic_write(CONFIG.with_suffix('.previous'), before)
    atomic_write(pending, json.dumps(dict(image=old, before=checksum(before), after=checksum(after))))
    try:
        apply(after, image)
    except Exception:
        recover()
        raise
    pending.unlink()


def main():
    os.chdir(ROOT)
    lock = open('.deploy.lock', 'a')
    fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    if sys.argv[1:] == ['--check']:
        check(not CONFIG.with_suffix('.pending').exists(), 'Pending recovery')
        request = candidate()
        healthy()
        print('Ready', configured(), request)
        return
    recover()
    request = candidate()
    if not request:
        return
    sha, image, context = request
    marker = ROOT / '.deploy-result'
    prefix = context + ' ' + sha + ' '
    if not marker.exists() or not marker.read_text().startswith(prefix):
        atomic_write(marker, prefix + 'failure')
        try:
            deploy(request)
            atomic_write(marker, prefix + 'success')
        finally:
            print(marker.read_text(), flush=True)
            api('statuses/' + sha, '-f', 'context=' + context,
                '-f', 'state=' + marker.read_text().split()[-1])
    else:
        state = marker.read_text().split()[-1]
        if not any(s['context'] == context and s['state'] == state
                   for s in api('commits/' + sha + '/statuses')):
            api('statuses/' + sha, '-f', 'context=' + context, '-f', 'state=' + state)


if __name__ == '__main__':
    main()
