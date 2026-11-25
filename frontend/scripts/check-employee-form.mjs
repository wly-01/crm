import assert from 'node:assert/strict'
import {PHONE_PATTERN, phoneMessage, optionalPasswordMessage} from '../src/utils/employee-form-validation.js'

assert.equal(phoneMessage('',false,false),'')
assert.equal(phoneMessage('1',true,false),'请输入正确的格式')
assert.equal(phoneMessage('',true,false),'请输入正确的格式')
assert.equal(phoneMessage('',false,true),'请输入手机号')
assert.equal(phoneMessage('1833659879',true,true),'请输入正确的手机号码')
assert.equal(phoneMessage('12812345678',false,true),'请输入正确的手机号码')
assert.equal(phoneMessage('13800000000',true,true),'')
for(const prefix of ['13','14','15','16','17','18','19'])assert.equal(PHONE_PATTERN.test(prefix+'123456789'),true)
for(const phone of ['12812345678','20912345678','00000000000','1380000000','138000000000','1380000000a','13800000000 ','１３８００００００００','138-0000-0000']) {
  assert.equal(phoneMessage(phone,true,false),'请输入正确的格式')
}
for(const password of ['',null,'   ','123456','Abcdef123!','x'.repeat(20)])assert.equal(optionalPasswordMessage(password),'')
for(const password of ['12345','x'.repeat(21)])assert.equal(optionalPasswordMessage(password),'密码长度需在6-20位之间')
console.log('Passed: initial/input/submission phone messages, phone prefixes, forbidden characters and optional password lengths')
