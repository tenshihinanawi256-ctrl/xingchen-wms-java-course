// Node 18+，仅对本机课程服务执行。通过环境变量传入测试账号，不输出密码或令牌。
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

const base = process.argv.includes('--proxy') ? 'http://127.0.0.1:3100/jeecgboot' : 'http://127.0.0.1:8080/jeecg-boot';
const { WMS_TEST_USER: username, WMS_TEST_PASSWORD: password } = process.env;
assert.ok(username && password, '请设置 WMS_TEST_USER 和 WMS_TEST_PASSWORD');
const loginResponse = await fetch(base + '/sys/mLogin', {
  method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username, password }),
});
assert.ok(loginResponse.ok, `请检查后端和代理是否就绪，登录接口 HTTP ${loginResponse.status}`);
const login = await loginResponse.json();
assert.ok(login.success && login.result.token, login.message || '登录失败');

async function request(method, path, data) {
  const res = await fetch(base + '/warehouse/wmsWarehouses/' + path, {
    method,
    headers: { 'X-Access-Token': login.result.token, 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  });
  assert.ok(res.ok, `${path} HTTP ${res.status}`);
  return res.json();
}

function ok(response) {
  assert.equal(response.success, true, response.message);
  return response.result;
}

function rejected(response, expected) {
  assert.equal(response.success, false, '应当拒绝此操作');
  assert.match(response.message, expected);
}

async function find(code) {
  const list = ok(await request('GET', 'list?warehouseCode=' + encodeURIComponent(code)));
  return list.records.filter(row => row.warehouseCode === code);
}

const prefix = 'TEST' + randomUUID().replaceAll('-', '');
const first = { warehouseCode: prefix + 'A', warehouseName: '功能三临时仓库甲', warehouseAttr: 'FINISHED_GOODS' };
const second = { ...first, warehouseCode: prefix + 'B', warehouseName: '功能三临时仓库乙' };
const codes = [first.warehouseCode, second.warehouseCode];
for (const code of codes) assert.equal((await find(code)).length, 0);

try {
  rejected(await request('POST', 'add', { ...first, warehouseName: '  ' }), /仓库名称/);
  rejected(await request('POST', 'add', { ...first, warehouseAttr: '' }), /仓库属性/);
  ok(await request('POST', 'add', { ...first, warehouseCode: ' ' + first.warehouseCode + ' ', id: prefix, status: 'ACTIVE' }));
  const [row] = await find(first.warehouseCode);
  assert.ok(row?.id && row.id !== prefix, '应由后端生成主键并规范化仓库代码');
  assert.equal(row.status, 'CREATED');
  assert.equal(row.status_dictText, '创建');
  const key = { id: row.id };
  const read = async () => ok(await request('GET', 'queryById?id=' + key.id));
  rejected(await request('POST', 'add', { ...first, warehouseCode: ' ' + first.warehouseCode }), /仓库代码已存在/);
  console.log('通过：必填校验、主键生成、固定创建、字典翻译、代码去空白与查重');

  const adds = await Promise.all([request('POST', 'add', second), request('POST', 'add', second)]);
  assert.equal(adds.filter(r => r.success).length, 1);
  assert.equal((await find(second.warehouseCode)).length, 1);
  const edited = { ...first, ...key, warehouseName: '功能三临时仓库甲改名', status: 'INACTIVE' };
  ok(await request('POST', 'edit', edited));
  assert.equal((await read()).warehouseName, edited.warehouseName);
  assert.equal((await read()).status, 'CREATED');
  rejected(await request('PUT', 'edit', { ...edited, warehouseCode: second.warehouseCode }), /仓库代码已存在/);
  assert.equal((await read()).warehouseCode, first.warehouseCode);
  console.log('通过：并发同码只新增一次、编辑排除自身、拒绝占用其他代码、忽略普通编辑的状态');

  rejected(await request('PUT', 'disable', key), /只有启用/);
  const results = await Promise.all([request('PUT', 'enable', key), request('POST', 'enable', key)]);
  assert.equal(results.filter(r => r.success).length, 1);
  assert.equal((await read()).status, 'ACTIVE');
  // 模拟另一位用户拿着启用前打开的旧弹窗保存。编辑资料不应撤销刚完成的启用。
  ok(await request('PUT', 'edit', { ...edited, status: row.status }));
  assert.equal((await read()).status, 'ACTIVE');
  rejected(await request('POST', 'enable', key), /只有创建或禁用/);
  ok(await request('POST', 'disable', key));
  assert.equal((await read()).status, 'INACTIVE');
  rejected(await request('PUT', 'disable', key), /只有启用/);
  ok(await request('PUT', 'enable', key));
  assert.equal((await read()).status, 'ACTIVE');
  assert.equal((await read()).warehouseName, edited.warehouseName);
  console.log('通过：创建不能直接禁用、并发启用、旧表单不覆盖状态、重复操作、禁用与重新启用');

  for (const action of ['enable', 'disable']) {
    rejected(await request('PUT', action, {}), /ID不能为空/);
    rejected(await request('POST', action, { id: prefix }), /仓库不存在/);
  }
  console.log('通过：空 ID 和不存在的仓库');
} finally {
  // 只清理本次生成的两个随机代码，失败时也执行。
  for (const code of codes) {
    for (const row of await find(code)) {
      ok(await request('DELETE', 'delete?id=' + encodeURIComponent(row.id)));
    }
    assert.equal((await find(code)).length, 0);
  }
  console.log('已清理本次测试仓库');
}
