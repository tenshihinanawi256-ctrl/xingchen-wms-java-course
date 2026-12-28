// Node 18+，只对本机课程服务运行。测试单用随机来源单号标记，finally 中按标记清理。
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

const base = process.argv.includes('--proxy') ? 'http://127.0.0.1:3100/jeecgboot' : 'http://127.0.0.1:8080/jeecg-boot';
const { WMS_TEST_USER: username, WMS_TEST_PASSWORD: password } = process.env;
assert.ok(username && password, '请先设置 WMS_TEST_USER 和 WMS_TEST_PASSWORD');
const login = await (await fetch(base + '/sys/mLogin', {
  method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username, password }),
})).json();
assert.ok(login.success && login.result.token, '本机测试用户登录失败');
const headers = { 'X-Access-Token': login.result.token, 'X-Tenant-Id': String(login.result.userInfo.loginTenantId) };
const api = '/inorder/wmsStockInOrders/';
const sourceNumber = 'F4-' + randomUUID();

async function call(path, data, method = data ? 'POST' : 'GET') {
  const res = await fetch(base + (path.startsWith('/') ? path : api + path), {
    method, headers: { ...headers, 'Content-Type': 'application/json' }, body: JSON.stringify(data),
  });
  assert.ok(res.ok, path + ' HTTP ' + res.status);
  return res.json();
}
function ok(response) {
  assert.equal(response.success, true, response.message);
  return response.result;
}
function rejected(response, reason) {
  assert.equal(response.success, false, '应当拒绝此操作');
  assert.match(response.message, reason);
}

const find = async () => ok(await call('list?sourceNumber=' + sourceNumber + '&pageSize=50')).records
  .filter(row => row.sourceNumber === sourceNumber);
const details = async id => ok(await call('queryWmsStockInOrderItemsByMainId?id=' + encodeURIComponent(id)));
const read = async id => ok(await call('queryById?id=' + encodeURIComponent(id)));
const remove = async id => ok(await call('delete?id=' + encodeURIComponent(id), undefined, 'DELETE'));

// 课程库已有多个货主及历史入库单。只读取它们的商品和主键，写操作全部针对新建的单据。
const warehouses = ok(await call('/warehouse/wmsWarehouses/list?status=ACTIVE')).records;
const warehouse = warehouses.find(row => row.status === 'ACTIVE');
assert.ok(warehouse, '需要一家已启用的仓库');
const samples = ok(await call('list?pageSize=100&column=createTime&order=desc')).records;
let sample;
let items;
for (const row of samples) {
  if (!row.ownerId) continue;
  const products = (await details(row.id)).filter(item => item.productName);
  if (products.length >= 2) {
    sample = row;
    items = products.slice(0, 2).map(({ productId }, i) => ({ productId, expectedQuantity: i ? 8 : 12 }));
    break;
  }
}
assert.ok(sample, '课程库中需要一张包含两种有效商品的入库单');
const order = { warehouseId: warehouse.id, sourceNumber, orderType: 'PURCHASE_IN', ownerId: sample.ownerId };
const payload = { ...order, wmsStockInOrderItemsList: items };
assert.equal((await find()).length, 0);
try {
  rejected(await call('add', { ...order, warehouseId: null }), /仓库/);
  rejected(await call('add', { ...order, wmsStockInOrderItemsList: [items[0], items[0]] }), /重复/);
  for (const expectedQuantity of [0, -1, 1.5, 2147483648]) {
    rejected(await call('add', { ...order, wmsStockInOrderItemsList: [{ ...items[0], expectedQuantity }] }), /正整数/);
  }
  rejected(await call('add', { ...order, wmsStockInOrderItemsList: [{ ...items[0], expectedQuantity: 2147483647 }, items[1]] }), /总数量/);
  const otherOwner = samples.find(row => row.ownerId && row.ownerId !== sample.ownerId);
  assert.ok(otherOwner, '需要另一位货主用于验证商品归属');
  rejected(await call('add', { ...payload, ownerId: otherOwner.ownerId }), /货主/);
  assert.equal((await find()).length, 0);
  console.log('通过 · 货主归属、必填仓库、重复商品和非法数量');

  const spoofed = {
    ...payload, id: sourceNumber, orderNumber: 'CLIENT', status: 'APPROVED', totalExpectedQuantity: 999, totalReceivedQuantity: 99,
    wmsStockInOrderItemsList: items.map(item => ({ ...item, orderId: 'CLIENT', status: 'RECEIVED', receivedQuantity: 99 })),
  };
  const [first, second] = await Promise.all([call('add', spoofed), call('add', order)]).then(results => results.map(ok));
  for (const row of [first, second]) {
    assert.match(row.orderNumber, /^ASN\d{12,}$/);
    assert.ok(row.id && row.id !== sourceNumber);
    assert.equal(row.status, 'INITIAL');
    assert.equal(row.totalReceivedQuantity, 0);
  }
  assert.notEqual(first.orderNumber, second.orderNumber);
  assert.equal(first.totalExpectedQuantity, 20);
  assert.equal(second.totalExpectedQuantity, 0);
  rejected(await call('submitAudit', { id: second.id }), /明细/);
  const lines = await details(first.id);
  assert.equal(lines.length, 2);
  assert.ok(lines.every(row => row.orderId === first.id && row.status === 'INITIAL' && row.receivedQuantity === 0 && row.productName));
  assert.equal((await find()).length, 2);
  console.log('通过 · 并发自动编号、初始状态、主从外键、合计和只读字段保护');

  if (process.argv.includes('--excel')) {
    const exported = await fetch(base + api + 'exportXls?selections=' + first.id, { headers });
    assert.ok(exported.ok, '导出失败');
    const file = await exported.blob();
    assert.ok(file.size && !file.type.includes('json'), '导出结果不是 Excel 文件');
    const upload = new FormData();
    upload.append('file', file, 'inorder.xls');
    ok(await (await fetch(base + api + 'importExcel', { method: 'POST', headers, body: upload })).json());
    const rows = await find();
    assert.equal(rows.length, 3);
    const imported = rows.find(row => row.id !== first.id && row.id !== second.id);
    assert.ok(imported && imported.orderNumber !== first.orderNumber);
    assert.equal(imported.status, 'INITIAL');
    assert.equal(imported.totalExpectedQuantity, 20);
    const saved = await details(imported.id);
    assert.deepEqual(saved.map(({ productId, expectedQuantity }) => ({ productId, expectedQuantity })), items);
    await remove(imported.id);
    console.log('通过 · Excel 导出再导入保留两行商品和合计，重新生成单号');
  }

  const key = { id: first.id };
  const assignment = { orderIds: [first.id], operator: login.result.userInfo.id };
  rejected(await call('/inorder/receiveTasks/add', assignment), /审核通过/);
  rejected(await call('/inorder/receiveTasks/add', { ...assignment, operator: sourceNumber }), /有效执行人/);
  ok(await call('edit', { ...order, ...key, status: 'RECEIVED', orderNumber: 'CLIENT' }));
  assert.equal((await details(first.id)).length, 2);
  rejected(await call('edit', { ...order, ...key, wmsStockInOrderItemsList: [items[0], items[0]] }), /重复/);
  assert.equal((await read(first.id)).totalExpectedQuantity, 20);
  ok(await call('edit', { ...order, ...key, remarks: '测试修改明细', wmsStockInOrderItemsList: [items[0]] }, 'PUT'));
  const after = await read(first.id);
  assert.equal(after.orderNumber, first.orderNumber);
  assert.equal(after.totalExpectedQuantity, 12);
  assert.equal(after.status, 'INITIAL');
  assert.equal((await details(first.id)).length, 1);
  console.log('通过 · 保留明细、编辑重算、单号与状态不被覆盖');

  const submits = await Promise.all([call('submitAudit', key), call('submitAudit', key)]);
  assert.equal(submits.filter(result => result.success).length, 1);
  assert.equal((await read(first.id)).status, 'SUBMITTED');
  rejected(await call('edit', { ...order, ...key, wmsStockInOrderItemsList: [] }), /初始或审核失败/);
  rejected(await call('deleteBatch?ids=' + [second.id, first.id].join(','), undefined, 'DELETE'), /初始或审核失败/);
  assert.equal((await find()).length, 2);
  rejected(await call('audit', { ...key, status: 'RECEIVING' }), /审核通过或审核失败/);
  ok(await call('audit', { ...key, status: 'REJECTED' }));
  assert.equal((await read(first.id)).status, 'REJECTED');
  ok(await call('edit', { ...order, ...key, wmsStockInOrderItemsList: [] }));
  assert.equal((await details(first.id)).length, 0);
  assert.equal((await read(first.id)).totalExpectedQuantity, 0);
  ok(await call('edit', { ...payload, ...key }));
  await remove(first.id);
  assert.equal((await details(first.id)).length, 0);
  console.log('通过 · 并发提交、审核驳回、批量删除保护、显式清空和主从删除');
} finally {
  for (const row of await find()) {
    if (row.status === 'SUBMITTED') ok(await call('audit', { id: row.id, status: 'REJECTED' }));
    await remove(row.id);
  }
  assert.equal((await find()).length, 0);
  console.log('本次回归测试单已清理');
}
