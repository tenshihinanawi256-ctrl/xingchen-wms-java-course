-- 在已有 PostgreSQL 课程库上执行。主从表、菜单、字典和 (order_id, product_id) 唯一索引已随课程库提供。
-- 若存在历史重复单号请先核对数据。此脚本不改写已有业务记录。
-- SELECT order_number, COUNT(*) FROM public.wms_stock_in_orders
-- WHERE order_number IS NOT NULL GROUP BY order_number HAVING COUNT(*) > 1;
CREATE UNIQUE INDEX IF NOT EXISTS uk_wms_stock_in_orders_order_number
    ON public.wms_stock_in_orders (order_number);
