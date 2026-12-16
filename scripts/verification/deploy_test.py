import importlib.util,os,pathlib,tempfile,time,unittest
ROOT=pathlib.Path(__file__).resolve().parents[2]
def module(name,file):
 spec=importlib.util.spec_from_file_location(name,ROOT/file);value=importlib.util.module_from_spec(spec);spec.loader.exec_module(value);return value
logs=module('logs','deploy/log_maintenance.py');env=module('env','deploy/validate_env.py')
class DeploymentTests(unittest.TestCase):
 def test_private_environment_validation_has_no_value_in_errors(self):
  with tempfile.TemporaryDirectory() as d:
   p=pathlib.Path(d)/'private.env';p.write_text('DB_PASSWORD=PRIVATE_CANARY\nAPP_PUBLIC_URL=http://localhost\n');p.chmod(0o600)
   result=env.validate(p,test=True);self.assertTrue(result);self.assertNotIn('PRIVATE_CANARY',str(result))
   p.write_text('SPRING_PROFILES_ACTIVE=prod\nSESSION_COOKIE_SECURE=true\nDB_URL=jdbc:postgresql://localhost/isolated\nDB_USERNAME=test\nDB_PASSWORD=PRIVATE_CANARY\nAPP_PUBLIC_URL=https://test.example.test\n');self.assertEqual(env.validate(p,test=True),[])
   p.chmod(0o644);self.assertIn('ENV_FILE_MODE_0600_REQUIRED',env.validate(p,test=True))
 def test_environment_symlink_is_never_followed(self):
  with tempfile.TemporaryDirectory() as d:
   p=pathlib.Path(d);(p/'real').write_text('DB_PASSWORD=CANARY');(p/'link').symlink_to(p/'real');self.assertEqual(env.validate(p/'link',True),['ENV_FILE_NOT_REGULAR'])
 def test_expiry_capacity_and_permissions_preserve_active_and_unrelated_files(self):
  with tempfile.TemporaryDirectory() as d:
   root=pathlib.Path(d);old=root/'application.2020-01-01.0.log.gz';old.write_bytes(b'a'*30);os.utime(old,(0,0))
   active=root/'application.log';active.write_bytes(b'a'*20)
   archive=root/'application.2026-12-05.0.log.gz';archive.write_bytes(b'a'*90)
   unrelated=root/'other-service.log';unrelated.write_text('PRESERVE')
   result=logs.maintain(root,max_bytes=100);self.assertFalse(old.exists());self.assertFalse(archive.exists());self.assertEqual(active.stat().st_size,20);self.assertEqual(unrelated.read_text(),'PRESERVE');self.assertTrue(result['withinTarget']);self.assertEqual(active.stat().st_mode&0o777,0o640);self.assertEqual(root.stat().st_mode&0o777,0o750)
 def test_log_symlinks_and_oversized_active_logs_fail_safely(self):
  with tempfile.TemporaryDirectory() as d:
   root=pathlib.Path(d);target=root/'unrelated';target.write_text('PRESERVE');link=root/'application.log';link.symlink_to(target)
   with self.assertRaises(ValueError):logs.maintain(root)
   self.assertEqual(target.read_text(),'PRESERVE');link.unlink();link.write_bytes(b'a'*101)
   self.assertFalse(logs.maintain(root,max_bytes=100)['withinTarget']);self.assertEqual(link.stat().st_size,101)
 def test_templates_keep_loopback_no_raw_logs_and_separate_request_ids(self):
  text=(ROOT/'deploy/nginx/tunit.conf.example').read_text();self.assertIn('listen 127.0.0.1:8081',text);self.assertIn('$upstream_http_x_request_id',text);self.assertIn('error_log /dev/null',text);self.assertIn('proxy_pass http://127.0.0.1:8080;',text)
  self.assertNotIn('$request_uri',text);self.assertNotIn('$args',text);self.assertNotIn('proxy_add_x_forwarded_for',text)
if __name__=='__main__':unittest.main()
