-- PostgreSQL 增量脚本，适用于已有课程库和新导入的课程库。执行前可用下列语句检查重复：
-- SELECT warehouse_code, count(*) FROM public.wms_warehouses GROUP BY warehouse_code HAVING count(*) > 1;
-- 与 Service 的查重范围一致，全表按代码唯一。若已有重复，创建索引会失败，不会改写业务数据。
CREATE UNIQUE INDEX IF NOT EXISTS uk_wms_warehouses_code
    ON public.wms_warehouses (warehouse_code);
