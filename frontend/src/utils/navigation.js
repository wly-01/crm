export function buildNavigation(tree, routes, user) {
  const pages=new Map()
  function collect(nodes,base='') {
    for(const r of nodes) {
      const path=`${base}/${r.path}`.replace(/\/+/g,'/')
      const codes=[r.meta?.menuCode,r.meta?.permission].filter(Boolean)
      if(r.component) for(const code of codes) pages.set(code,{path,icon:r.meta?.icon})
      collect(r.children || [],path)
    }
  }
  collect(routes)
  const admin=user?.roleCodes?.includes('ROLE_ADMIN') || user?.roles?.includes('系统管理员')
  function visit(n,root) {
    if(n.status!==1 || n.type===3) return null
    if(user?.handoverOnly && !['clue','clue:lead'].includes(n.code)) return null
    if(!admin && !user?.permissions?.some(p=>p===n.code || p===root || p.startsWith(n.code+':'))) return null
    const children=(n.children || []).map(c=>visit(c,root)).filter(Boolean).sort((a,b)=>a.sort-b.sort || a.id-b.id)
    const page=pages.get(n.code)
    return {id:n.id,path:n.code,fullPath:page?.path || `/menu/${n.id}`,sort:n.sortOrder ?? 0,
      meta:{title:n.name,icon:n.icon || page?.icon || 'Document'},...(children.length ? {children} : {})}
  }
  return tree.map(n=>visit(n,n.code)).filter(Boolean).sort((a,b)=>a.sort-b.sort || a.id-b.id)
}
