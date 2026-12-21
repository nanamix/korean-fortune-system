from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

import deploy


class RecoveryTest(unittest.TestCase):
    def setUp(self):
        tmp = TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.config = Path(tmp.name) / 'lenovo.yml'
        self.config.write_text('    image: old\n')
        self.pending = self.config.with_suffix('.pending')
        self.request = ('revision', 'new', 'probe')
        self.start(patch.object(deploy, 'CONFIG', self.config))
        self.start(patch.object(deploy, 'configured', return_value='old'))
        self.start(patch.object(deploy, 'healthy'))
        self.start(patch.object(deploy, 'candidate', return_value=self.request))
        self.start(patch.object(deploy, 'run', side_effect=['old', '', 'revision']))

    def start(self, mock):
        self.addCleanup(mock.stop)
        return mock.start()

    def interrupt(self):
        def stop(text, image):
            self.config.write_text(text)
            raise SystemExit()

        with patch.object(deploy, 'apply', side_effect=stop), self.assertRaises(SystemExit):
            deploy.deploy(self.request)
        self.assertTrue(self.pending.exists())

    def test_resume_after_interrupt(self):
        self.interrupt()
        with patch.object(deploy, 'apply') as apply:
            deploy.recover()
            deploy.recover()
            apply.assert_called_once_with('    image: old\n', 'old')
        self.assertFalse(self.pending.exists())

    def test_keep_manual_changes(self):
        self.interrupt()
        self.config.write_text('manual change')
        with patch.object(deploy, 'apply') as apply, self.assertRaisesRegex(RuntimeError, 'manual review'):
            deploy.recover()
        apply.assert_not_called()
        self.assertTrue(self.pending.exists())

    def test_retry_failed_rollback(self):
        self.interrupt()
        with patch.object(deploy, 'apply', side_effect=RuntimeError), self.assertRaises(RuntimeError):
            deploy.recover()
        self.assertTrue(self.pending.exists())

    def test_success_needs_no_recovery(self):
        with patch.object(deploy, 'apply') as apply:
            deploy.deploy(self.request)
            deploy.recover()
            apply.assert_called_once_with('    image: new\n', 'new')
        self.assertFalse(self.pending.exists())
