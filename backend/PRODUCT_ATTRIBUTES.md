# 产品分类与扩展属性

已执行数据库迁移 database/migrations/016_product_category_attributes.sql。
分类复用 crm_product_category：parent_code 指向一级分类编码，attributes JSON 保存属性模板数组。
产品复用 crm_product：attributes JSON 保存以属性编码为键的实际值；packings JSON 保存包装换算数组。
不按商品种类新增表。

分类 GET/POST /api/product-categories、PUT/DELETE /api/product-categories/{id}。
请求新增 parentCode（一级为null）及 attributes（数组）；返回扁平分类列表，由页面按parentCode显示树。
模板元素包含 code、name、type（text/number/integer/select）、unit、required，单选可配置options字符串数组。

产品 GET/POST /api/products、GET/PUT/DELETE /api/products/{id}。
新增属性 attributes 对象、packings 数组；规格spec、品牌brand、材质material、颜色color、来源source、排序sortOrder、说明remark一同保存。
旧价格页不提交扩展字段时，后端保留已有属性、包装和库存。
分类有下级或已关联产品时不可删除；有下级时禁止修改分类编码；名称改动同步产品分类名称。

浏览器原crm_cat_meta_v3数据不会自动上传或清除，分类页提供“导入原本地分类”按钮。
导入已有分类时，仅补充空模板，不覆盖已有配置。导入后新增和修改均保存数据库。
自动化集成测试事务回滚，不会保留测试分类或测试产品。
