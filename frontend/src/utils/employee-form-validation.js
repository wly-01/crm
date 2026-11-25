export const PHONE_PATTERN = /^1[3-9][0-9]{9}$/

export function phoneMessage(value, touched = false, submitted = false) {
  if (!touched && !submitted) return ''
  if (!value && submitted) return '请输入手机号'
  return PHONE_PATTERN.test(value || '') ? '' : submitted ? '请输入正确的手机号码' : '请输入正确的格式'
}

// A blank password defaults only during creation; editing preserves the old hash.
export function optionalPasswordMessage(value) {
  if (!value || !value.trim()) return ''
  return value.length >= 6 && value.length <= 20 ? '' : '密码长度需在6-20位之间'
}
