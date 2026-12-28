package org.jeecg.modules.wms.inorder.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.exception.JeecgBootBizTipException;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrdersService;
import org.jeecg.modules.wms.inorder.vo.WmsStockInOrdersPage;
import org.jeecgframework.poi.excel.ExcelImportUtil;
import org.jeecgframework.poi.excel.def.NormalExcelConstants;
import org.jeecgframework.poi.excel.entity.ExportParams;
import org.jeecgframework.poi.excel.entity.ImportParams;
import org.jeecgframework.poi.excel.view.JeecgEntityExcelView;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Tag(name = "入库单")
@RestController
@RequestMapping("/inorder/wmsStockInOrders")
@RequiredArgsConstructor
public class WmsStockInOrdersController {
    private final IWmsStockInOrdersService wmsStockInOrdersService;
    private final IWmsStockInOrderItemsService itemsService;

    @Operation(summary = "入库单分页查询")
    @GetMapping("/list")
    public Result<IPage<WmsStockInOrders>> queryPageList(WmsStockInOrders order,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize, HttpServletRequest request) {
        QueryWrapper<WmsStockInOrders> query = QueryGenerator.initQueryWrapper(order, request.getParameterMap());
        query.orderByDesc("id");
        return Result.OK(wmsStockInOrdersService.page(new Page<>(pageNo, pageSize), query));
    }

    @AutoLog("入库单-新增")
    @Operation(summary = "创建入库单及商品明细")
    @RequiresPermissions("inorder:wms_stock_in_orders:add")
    @PostMapping("/add")
    public Result<WmsStockInOrders> add(@RequestBody WmsStockInOrdersPage page) {
        // 图 199 的入口同时保留子表数组，避免将 Page 复制成主表实体后漏掉明细。
        return Result.OK("添加成功！", wmsStockInOrdersService.add(page));
    }

    @AutoLog("入库单-编辑")
    @RequiresPermissions("inorder:wms_stock_in_orders:edit")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody WmsStockInOrdersPage page) {
        wmsStockInOrdersService.updateMain(page);
        return Result.OK("编辑成功！");
    }

    @GetMapping("/queryById")
    public Result<WmsStockInOrders> queryById(@RequestParam("id") String id) {
        WmsStockInOrders order = wmsStockInOrdersService.getById(id);
        return order == null ? Result.error("入库单不存在") : Result.OK(order);
    }

    @Operation(summary = "按入库单主键加载商品明细")
    @GetMapping("/queryWmsStockInOrderItemsByMainId")
    public Result<List<WmsStockInOrderItems>> queryWmsStockInOrderItemsListByMainId(@RequestParam("id") String id) {
        return Result.OK(itemsService.selectByMainId(id));
    }

    @AutoLog("入库单-删除")
    @RequiresPermissions("inorder:wms_stock_in_orders:delete")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam("id") String id) {
        wmsStockInOrdersService.delBatchMain(List.of(id));
        return Result.OK("删除成功！");
    }

    @AutoLog("入库单-批量删除")
    @RequiresPermissions("inorder:wms_stock_in_orders:deleteBatch")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam("ids") String ids) {
        wmsStockInOrdersService.delBatchMain(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功！");
    }

    @AutoLog("入库单-提交审核")
    @RequiresPermissions("inorder:wms_stock_in_orders:edit")
    @PostMapping("/submitAudit")
    public Result<String> submitAudit(@RequestBody WmsStockInOrders order) {
        wmsStockInOrdersService.submitAudit(order.getId());
        return Result.OK("已提交审核");
    }

    @AutoLog("入库单-审核")
    @RequiresPermissions("inorder:wms_stock_in_orders:audit")
    @PostMapping("/audit")
    public Result<String> audit(@RequestBody WmsStockInOrders order) {
        wmsStockInOrdersService.audit(order.getId(), order.getStatus());
        return Result.OK("审核完成");
    }

    @RequiresPermissions("inorder:wms_stock_in_orders:exportXls")
    @GetMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, WmsStockInOrders filter) {
        QueryWrapper<WmsStockInOrders> query = QueryGenerator.initQueryWrapper(filter, request.getParameterMap());
        String selections = request.getParameter("selections");
        if (StringUtils.hasText(selections)) {
            query.in("id", Arrays.asList(selections.split(",")));
        }
        List<WmsStockInOrdersPage> rows = new ArrayList<>();
        for (WmsStockInOrders order : wmsStockInOrdersService.list(query)) {
            WmsStockInOrdersPage page = new WmsStockInOrdersPage();
            BeanUtils.copyProperties(order, page);
            page.setWmsStockInOrderItemsList(itemsService.selectByMainId(order.getId()));
            rows.add(page);
        }
        LoginUser user = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        ModelAndView view = new ModelAndView(new JeecgEntityExcelView());
        view.addObject(NormalExcelConstants.FILE_NAME, "入库单");
        view.addObject(NormalExcelConstants.CLASS, WmsStockInOrdersPage.class);
        view.addObject(NormalExcelConstants.PARAMS, new ExportParams("入库单", "导出人：" + user.getRealname(), "入库单"));
        view.addObject(NormalExcelConstants.DATA_LIST, rows);
        return view;
    }

    @RequiresPermissions("inorder:wms_stock_in_orders:importExcel")
    @PostMapping("/importExcel")
    public Result<String> importExcel(MultipartHttpServletRequest request) {
        MultipartFile file = request.getFileMap().values().stream().findFirst().orElse(null);
        if (file == null || file.isEmpty()) {
            return Result.error("请选择入库单文件");
        }
        ImportParams params = new ImportParams();
        params.setTitleRows(2);
        params.setHeadRows(2);
        params.setNeedSave(false);
        List<WmsStockInOrdersPage> rows;
        try (InputStream input = file.getInputStream()) {
            rows = ExcelImportUtil.importExcel(input, WmsStockInOrdersPage.class, params);
        } catch (Exception e) {
            throw new JeecgBootBizTipException("读取入库单失败，请核对表头和文件格式", e);
        }
        if (rows.isEmpty()) {
            return Result.error("文件中没有入库单数据");
        }
        wmsStockInOrdersService.importOrders(rows);
        return Result.OK("成功导入 " + rows.size() + " 张入库单");
    }
}
