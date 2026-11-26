export class CrmClient {
  constructor(private base: string, private token: string) {
    const u = new URL(base);
    if (!['http:', 'https:'].includes(u.protocol) || u.username || u.password || u.search || u.hash) throw new Error('Invalid CRM API URL');
  }
  async request(path: string, method = 'GET', body?: unknown): Promise<any> {
    if (!this.token) throw new Error('CRM_API_TOKEN 未配置，请在本地配置有效 CRM JWT');
    const response = await fetch(this.base.replace(/\/$/, '') + path, {
      method, redirect: 'error', signal: AbortSignal.timeout(15000),
      headers: { Authorization: `Bearer ${this.token}`, 'Content-Type': 'application/json' },
      ...(body === undefined ? {} : {body: JSON.stringify(body)})
    });
    if (!response.ok) {
      if(response.status===400){const error=await response.json().catch(()=>null) as any;if(typeof error?.message==='string')throw new Error('CRM校验未通过：'+error.message.slice(0,300));}
      throw new Error(`CRM HTTP ${response.status}；请检查凭证、权限及后端状态`);
    }
    const result = await response.json() as any;
    if (result.code !== 0 && result.code !== 200) throw new Error('CRM 拒绝操作：' + String(result.message || '业务校验失败').slice(0, 300));
    return result.data;
  }
}
