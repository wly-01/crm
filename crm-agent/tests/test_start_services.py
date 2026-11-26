import unittest,sys,os
from pathlib import Path
from unittest.mock import patch,MagicMock,mock_open
sys.path.insert(0,str(Path(__file__).parents[1]))
import start_services as startup
class StartupTests(unittest.TestCase):
 def test_partial_start_failure_reaps_only_created_child(self):
  child=MagicMock();child.pid=123;child.poll.return_value=None
  keys={k:'x'*32 for k in ['AGENT_INTERNAL_KEY','PRODUCT_MCP_AGENT_KEY','CUSTOMER_MCP_KEY','QUOTATION_MCP_KEY','ORDER_MCP_KEY','AFTER_SALES_MCP_KEY','ACCOUNT_MCP_KEY']}
  with patch.dict(os.environ,keys),patch.object(startup,'sync_config'),patch.object(startup,'load_env'),patch.object(Path,'exists',return_value=True),patch.object(startup.socket,'socket') as sock,patch('builtins.open',mock_open()),patch.object(startup.subprocess,'Popen',side_effect=[child,RuntimeError('spawn failed')]):
   sock.return_value.__enter__.return_value.connect_ex.return_value=1
   with self.assertRaisesRegex(RuntimeError,'spawn failed'):startup.main()
   child.terminate.assert_called_once();child.wait.assert_called_once_with(timeout=4)
 def test_occupied_port_starts_nothing(self):
  keys={'AGENT_INTERNAL_KEY':'x'*32,'PRODUCT_MCP_AGENT_KEY':'x'*32}
  with patch.dict(os.environ,keys),patch.object(startup,'sync_config'),patch.object(startup,'load_env'),patch.object(startup.socket,'socket') as sock,patch.object(startup.subprocess,'Popen') as spawn:
   sock.return_value.__enter__.return_value.connect_ex.return_value=0
   with self.assertRaises(SystemExit):startup.main()
   spawn.assert_not_called()
