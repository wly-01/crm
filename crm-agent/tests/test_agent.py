import unittest, sys, json, os
from pathlib import Path
from unittest.mock import patch
sys.path.insert(0,str(Path(__file__).parents[1]))
import agent

class AgentTests(unittest.TestCase):
 def test_time_without_model(self):
  events=[]
  with patch.dict(os.environ,{'MODEL_API_KEY':'','MODEL_NAME':''}):
   result=agent.run({'text':'当前时间','token':'secret'},events.append)
  self.assertIn('北京时间',result['answer']);self.assertNotIn('secret',json.dumps(events))
 def test_date_offset_validation(self):
  self.assertEqual('Asia/Shanghai',agent.system_time(5)['timezone'])
  for x in (True,4000,'5'):
   with self.assertRaises(agent.SafeError):agent.system_time(x)
 def test_unconfigured_does_not_fake_answer(self):
  with patch.dict(os.environ,{'MODEL_API_KEY':'','MODEL_NAME':''}):
   with self.assertRaisesRegex(agent.SafeError,'尚未配置模型'):agent.run({'text':'查询产品','token':'secret'})
 def test_model_tools_and_summary(self):
  tool={'role':'assistant','content':None,'tool_calls':[{'id':'c1','type':'function','function':{'name':'get_product','arguments':'{"id":1}'}}]}
  final={'content':json.dumps({'answer':'毛巾售价20元','needs':['客户已说明：100条毛巾'],'pending':['规格待确认'],'suggestedReply':'请确认规格'})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'fake','MODEL_NAME':'test'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'get_product','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',return_value={'content':[{'type':'text','text':'{"price":20}'}]}) as call,patch.object(agent,'model',side_effect=[tool,final]) as model:
   events=[];result=agent.run({'text':'100条毛巾','token':'private-user-token','mode':'customer'},events.append)
   self.assertEqual(result['pending'],['规格待确认']);call.assert_called_once_with('get_product',{'id':1})
   self.assertNotIn('private-user-token',json.dumps(model.call_args_list,default=str))
   self.assertEqual('tool',model.call_args_list[-1].args[0][-1]['role'])
 def test_forbidden_tools(self):
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[]),patch.object(agent,'model',return_value={'tool_calls':[{'function':{'name':'delete_product'}}]}):
   with self.assertRaisesRegex(agent.SafeError,'未授权'):agent.run({'text':'删除','token':'s'})
 def test_cancel_before_tool(self):
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}):
   with self.assertRaisesRegex(agent.SafeError,'停止'):agent.run({'text':'查询产品','token':'s'},cancelled=lambda:True)
 def test_invalid_summary(self):
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[]),patch.object(agent,'model',return_value={'content':'{"answer":"hi","needs":"wrong"}'}):
   with self.assertRaisesRegex(agent.SafeError,'校验失败'):agent.run({'text':'你好','token':'s'})
 def test_mcp_handshake_and_identity(self):
  seen=[]
  def fake(url,body,headers):
   seen.append((body,dict(headers)))
   result={'protocolVersion':'2025-03-26'} if body['method']=='initialize' else {'tools':[{'name':'get_product'},{'name':'delete_product'}]}
   return ({'jsonrpc':'2.0','id':body.get('id'),'result':result},{})
  with patch.object(agent,'post',side_effect=fake):
   c=agent.McpClient('user-a');self.assertEqual(['get_product'],[t['name'] for t in c.tools()])
  self.assertEqual('notifications/initialized',seen[1][0]['method']);self.assertEqual('user-a',seen[2][1]['X-CRM-Token']);self.assertEqual('2025-03-26',seen[2][1]['MCP-Protocol-Version'])
 def test_customer_tools_are_bound_to_session_and_not_available_unlinked(self):
  def tools(client):
   names=['get_linked_customer'] if client.allowed==agent.CUSTOMER_TOOLS else ['get_product']
   return [{'name':n,'inputSchema':{'type':'object'}} for n in names]
  messages=[{'tool_calls':[{'id':'c','function':{'name':'get_linked_customer','arguments':'{}'}}]}, {'content':json.dumps({'answer':'已核对关联客户','needs':[],'pending':[],'suggestedReply':''})}]
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',autospec=True,side_effect=tools),patch.object(agent.McpClient,'call',autospec=True,return_value={'customer':{'name':'客户A'}}) as call,patch.object(agent,'model',side_effect=messages):
   result=agent.run({'text':'查看此客户','token':'token-a','sessionId':12,'customerId':7})
   c=call.call_args.args[0];self.assertEqual('12',c.headers['X-CRM-Session']);self.assertEqual('token-a',c.headers['X-CRM-Token']);self.assertEqual('已核对关联客户',result['answer'])
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',autospec=True,side_effect=tools),patch.object(agent,'model',return_value=messages[0]):
   with self.assertRaisesRegex(agent.SafeError,'未授权'):agent.run({'text':'查看客户','token':'token-a'})
 def test_quotation_can_prepare_but_cannot_confirm_formal_save(self):
  def tools(client):
   names=['prepare_quotation_proposal'] if client.allowed==agent.QUOTATION_TOOLS else []
   return [{'name':n,'inputSchema':{'type':'object'}} for n in names]
  calls=[{'tool_calls':[{'id':'p','function':{'name':'prepare_quotation_proposal','arguments':'{"name":"建议"}'}}]}, {'content':json.dumps({'answer':'已准备预览，请在页面确认','needs':[],'pending':['用户确认'],'suggestedReply':''})}]
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x','QUOTATION_MCP_KEY':'test-key'}),patch.object(agent.McpClient,'tools',autospec=True,side_effect=tools),patch.object(agent.McpClient,'call',autospec=True,return_value={'id':1,'status':'pending'}) as call,patch.object(agent,'model',side_effect=calls):
   result=agent.run({'text':'准备建议','token':'user-a','sessionId':12,'customerId':7,'runKey':'run-12345678'})
   self.assertIn('页面确认',result['answer']);self.assertEqual('run-12345678',call.call_args.args[0].headers['X-CRM-Run'])
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x','QUOTATION_MCP_KEY':'test-key'}),patch.object(agent.McpClient,'tools',autospec=True,side_effect=tools),patch.object(agent,'model',return_value={'tool_calls':[{'function':{'name':'confirm_quotation'}}]}):
   with self.assertRaisesRegex(agent.SafeError,'未授权'):agent.run({'text':'保存','token':'a','sessionId':12,'customerId':7})

 def test_invalid_format_repaired_once(self):
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[]),patch.object(agent,'model',side_effect=[{'content':'bad'},{'content':'{"answer":"请先关联客户","needs":[],"pending":[],"suggestedReply":""}'}]) as model:
   result=agent.run({'text':'客户跟进','token':'s'})
   self.assertEqual('请先关联客户',result['answer']);self.assertEqual(2,model.call_count)

 def test_order_query_cannot_be_skipped(self):
  tool={'tool_calls':[{'id':'o1','function':{'name':'list_customer_orders','arguments':'{}'}}]}
  final={'content':json.dumps({'answer':'filter=all记录','needs':[],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x','ORDER_MCP_KEY':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'list_customer_orders','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',return_value={'items':[]}) as call,patch.object(agent,'model',side_effect=[{'content':'本轮不调用工具'},tool,final]):
   result=agent.run({'text':'查询已发完订单和已签收物流','token':'s','customerId':7,'sessionId':1})
   call.assert_called_once();self.assertNotIn('filter=',result['answer'])

 def test_return_query_counts_as_order_evidence(self):
  tool={'tool_calls':[{'id':'r1','function':{'name':'list_order_returns','arguments':'{"orderId":9}'}}]}
  final={'content':json.dumps({'answer':'未发现退货','needs':[],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x','AFTER_SALES_MCP_KEY':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':n,'inputSchema':{'type':'object'}} for n in ['list_customer_orders','list_order_returns']]),patch.object(agent.McpClient,'call',return_value={'items':[]}),patch.object(agent,'model',side_effect=[tool,final]) as model:
   result=agent.run({'text':'查询客户订单退货记录','token':'s','customerId':7,'sessionId':1})
   self.assertEqual('未发现退货',result['answer']);self.assertEqual(2,model.call_count)

 def test_final_model_request_omits_empty_tools(self):
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'test'}),patch.object(agent,'post',return_value=({'choices':[{'message':{'content':'ok'}}]},{})) as post:
   agent.model([{'role':'user','content':'总结'}],[])
   self.assertNotIn('tools',post.call_args.args[1])

 def test_mcp_envelope_return_assessment_overrides_wrong_model(self):
  tool={'tool_calls':[{'id':'r1','function':{'name':'list_order_returns','arguments':'{"orderId":9}'}}]}
  raw={'items':[{'return_no':'R1','status':'待退款','refundRecorded':False,'items':[{'product_name':'毛巾','quantity':2,'received_quantity':2,'good_quantity':2}]}]}
  final={'content':json.dumps({'answer':'差异未结案','needs':[],'pending':['差异未结案'],'suggestedReply':'差异未结案'})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x','AFTER_SALES_MCP_KEY':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'list_order_returns','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',return_value={'content':[{'type':'text','text':json.dumps(raw)}]}),patch.object(agent,'model',side_effect=[tool,final]):
   result=agent.run({'text':'查询退货记录','token':'s','customerId':7,'sessionId':1})
   self.assertIn('无短收差异',result['answer']);self.assertNotIn('差异未结案',json.dumps(result,ensure_ascii=False));self.assertIn('待退款',result['answer'])

 def test_uninspected_shortage_and_refunded_returns(self):
  for received,good,refunded,expected in [(None,None,False,'验收尚未完整登记'),(1,1,False,'存在数量差异'),(2,2,True,'系统已登记退款')]:
   with self.subTest(received=received,refunded=refunded):
    tool={'tool_calls':[{'id':'r1','function':{'name':'list_order_returns','arguments':'{"orderId":9}'}}]}
    raw={'items':[{'return_no':'R1','status':'已退款' if refunded else '待收货','refundRecorded':refunded,'items':[{'product_name':'毛巾','quantity':2,'received_quantity':received,'good_quantity':good}]}]}
    final={'content':json.dumps({'answer':'猜测结案','needs':[],'pending':[],'suggestedReply':''})}
    with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x','AFTER_SALES_MCP_KEY':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'list_order_returns','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',return_value={'content':[{'type':'text','text':json.dumps(raw)}]}),patch.object(agent,'model',side_effect=[tool,final]):
     result=agent.run({'text':'查询退货','token':'s','customerId':7,'sessionId':1})
     self.assertIn(expected,result['answer']);self.assertNotIn('猜测结案',result['answer'])

 def test_normalize_empty_and_denied_are_distinct(self):
  self.assertEqual({'items':[],'total':0},agent.normalize_tool_result({'content':[{'type':'text','text':'{"items":[],"total":0}'}]}))
  failure={'isError':True,'content':[{'type':'text','text':'没有权限'}]}
  self.assertIs(failure,agent.normalize_tool_result(failure))
 def test_return_query_preserves_previous_needs(self):
  tool={'tool_calls':[{'id':'r1','function':{'name':'list_order_returns','arguments':'{"orderId":9}'}}]}
  final={'content':json.dumps({'answer':'没有退货','needs':['覆盖旧需求'],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x','AFTER_SALES_MCP_KEY':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'list_order_returns','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',return_value={'content':[{'type':'text','text':'{"items":[],"total":0}'}]}),patch.object(agent,'model',side_effect=[tool,final]):
   result=agent.run({'text':'查询退货','token':'s','customerId':7,'sessionId':1,'previousSummary':{'needs':['客户需要100条毛巾']}})
   self.assertEqual(['客户需要100条毛巾'],result['needs']);self.assertIn('没有退货记录',result['answer'])

 def test_internal_account_query_does_not_become_customer_requirement(self):
  final={'content':json.dumps({'answer':'未收339元','needs':['客户已说明：查询未收款'],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[]),patch.object(agent,'model',return_value=final):
   r=agent.run({'text':'查询未收款','token':'s','mode':'question','previousSummary':{'needs':['客户需要100条毛巾']}})
   self.assertEqual(['客户需要100条毛巾'],r['needs'])
 def test_customer_excerpt_is_labeled_unconfirmed(self):
  final={'content':json.dumps({'answer':'已整理','needs':['客户已说明：100条毛巾'],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[]),patch.object(agent,'model',return_value=final):
   r=agent.run({'text':'需要100条毛巾','token':'s','mode':'customer'})
   self.assertTrue(r['needs'][0].startswith('客户原话摘录（待核实）：'))

 def test_permission_filter_blocks_discovered_tool(self):
  final={'content':json.dumps({'answer':'通用回答','needs':[],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'get_product','inputSchema':{'type':'object'}}]),patch.object(agent,'model',return_value=final) as model:
   agent.run({'text':'你好','token':'s','allowedTools':['get_system_time']})
   self.assertEqual(['get_system_time'],[t['function']['name'] for t in model.call_args.args[1]])

 def test_model_cannot_call_tool_filtered_by_permissions(self):
  forged={'tool_calls':[{'id':'x','function':{'name':'get_product','arguments':'{"id":1}'}}]}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'get_product','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call') as call,patch.object(agent,'model',return_value=forged):
   with self.assertRaisesRegex(agent.SafeError,'未授权'):agent.run({'text':'查询产品','token':'s','allowedTools':['get_system_time']})
   call.assert_not_called()

 def test_partial_page_never_claims_complete_without_notice(self):
  tool={'tool_calls':[{'id':'o1','function':{'name':'list_customer_orders','arguments':'{"page":1,"pageSize":1}'}}]}
  final={'content':json.dumps({'answer':'查询结果','needs':[],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'list_customer_orders','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',return_value={'items':[{'id':1}],'total':2}),patch.object(agent,'model',side_effect=[tool,final]):
   r=agent.run({'text':'查询订单','token':'s'})
   self.assertIn('不代表该客户全部记录',r['answer'])
 def test_long_context_is_bounded_and_current_question_last(self):
  final={'content':json.dumps({'answer':'ok','needs':[],'pending':[],'suggestedReply':''})}
  history=[{'role':'user','content':'旧消息'+str(i)} for i in range(40)]
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[]),patch.object(agent,'model',return_value=final) as model:
   agent.run({'text':'新问题','token':'s','history':history})
   messages=model.call_args.args[0];self.assertFalse(any(m.get('content')=='旧消息0' for m in messages));self.assertTrue(any(m.get('content')=='内部提问：新问题' for m in messages));self.assertEqual(16,sum(m.get('content','').startswith('旧消息') for m in messages))

 def test_inspection_permission_does_not_imply_ticket_or_quote(self):
  rights=['get_system_time','list_fulfillment_orders','list_return_inspections']
  r=agent.run({'text':'查询我有权查看的售后工单','token':'s','allowedTools':rights})
  self.assertIn('不能查询售后工单',r['answer'])
  r=agent.run({'text':'我有什么权限','token':'s','allowedTools':rights})
  self.assertIn('退货验收查询',r['answer']);self.assertNotIn('报价建议预览',r['answer'])

 def test_legacy_internal_summary_is_not_retained_as_purchase_need(self):
  self.assertEqual(['客户需要100条毛巾'],agent.clean_purchase_needs(['客户已说明（内部提问）：查询未收款','客户需要100条毛巾','内部权限查询（非客户需求）']))
  r=agent.run({'text':'我的权限','token':'s','allowedTools':['get_system_time'],'previousSummary':{'needs':['客户已说明（内部提问）：查询未收款']}})
  self.assertEqual([],r['needs'])

 def test_authorized_but_unavailable_is_not_claimed_available(self):
  with patch.object(agent.McpClient,'tools',side_effect=agent.SafeError('连接失败')),patch.object(agent,'model') as model:
   result=agent.run({'text':'我的权限','token':'s','allowedTools':['get_system_time','list_products']})
   self.assertIn('已授权但未发现可用工具',result['answer']);self.assertIn('本轮工具连接成功（尚未验证业务查询）：系统时间查询',result['answer']);model.assert_not_called()

 def test_auto_continuation_is_bounded_and_partial_is_visible(self):
  tool={'tool_calls':[{'id':'o1','function':{'name':'list_customer_orders','arguments':'{"page":1,"pageSize":1}'}}]}
  final={'content':json.dumps({'answer':'订单结果','needs':[],'pending':[],'suggestedReply':''})}
  for interrupted in [False,True]:
   with self.subTest(interrupted=interrupted):
    responses=[{'items':[{'id':1}],'total':4},agent.SafeError('中断')] if interrupted else [{'items':[{'id':i}],'total':4} for i in range(1,4)]
    with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'list_customer_orders','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',side_effect=responses) as call,patch.object(agent,'model',side_effect=[tool,final]):
     result=agent.run({'text':'查询全部订单','token':'s'})
     self.assertIn('不代表该客户全部记录',result['answer']);self.assertEqual(2 if interrupted else 3,call.call_count)

 def test_cross_turn_resume_and_revoked_permission(self):
  checkpoint={'tool':'list_customer_orders','args':{'page':4,'pageSize':1},'totalAtQuery':5}
  final={'content':json.dumps({'answer':'续查结果','needs':[],'pending':[],'suggestedReply':''})}
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[{'name':'list_customer_orders','inputSchema':{'type':'object'}}]),patch.object(agent.McpClient,'call',side_effect=lambda name,args:{'items':[{'id':args['page']}],'total':7}) as call,patch.object(agent,'model',return_value=final):
   r=agent.run({'text':'继续查询','token':'s','previousSummary':{'continuations':[checkpoint]}})
   self.assertEqual(4,call.call_args_list[0].args[1]['page']);self.assertEqual(7,r['continuations'][0]['args']['page'])
  with patch.dict(os.environ,{'MODEL_API_KEY':'x','MODEL_NAME':'x'}),patch.object(agent.McpClient,'tools',return_value=[]):
   with self.assertRaisesRegex(agent.SafeError,'权限已变化'):agent.run({'text':'继续查询','token':'s','previousSummary':{'continuations':[checkpoint]}})

if __name__=='__main__':unittest.main()
