package org.jeecg.modules.wms.warehouse.controller;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.exception.JeecgBootBizTipException;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.service.IWmsWarehousesService;
import org.jeecgframework.poi.excel.ExcelImportUtil;
import org.jeecgframework.poi.excel.entity.ImportParams;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;

import org.jeecg.common.system.base.controller.JeecgController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.apache.shiro.authz.annotation.RequiresPermissions;

@Tag(name = "仓库表")
@RestController
@RequestMapping("/warehouse/wmsWarehouses")
@Slf4j
public class WmsWarehousesController extends JeecgController<WmsWarehouses, IWmsWarehousesService> {
    @Autowired
    private IWmsWarehousesService wmsWarehousesService;

    @Operation(summary = "仓库表-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<WmsWarehouses>> queryPageList(WmsWarehouses wmsWarehouses,
                                                      @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                      @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                      HttpServletRequest req) {
        QueryWrapper<WmsWarehouses> queryWrapper = QueryGenerator.initQueryWrapper(wmsWarehouses, req.getParameterMap());
        Page<WmsWarehouses> page = new Page<WmsWarehouses>(pageNo, pageSize);
        IPage<WmsWarehouses> pageList = wmsWarehousesService.page(page, queryWrapper);
        return Result.OK(pageList);
    }

    @AutoLog(value = "仓库表-添加")
    @Operation(summary = "仓库表-添加")
    @RequiresPermissions("warehouse:wms_warehouses:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody WmsWarehouses wmsWarehouses) {
        wmsWarehousesService.add(wmsWarehouses);
        return Result.OK("添加成功！");
    }

    @AutoLog(value = "仓库表-编辑")
    @Operation(summary = "仓库表-编辑")
    @RequiresPermissions("warehouse:wms_warehouses:edit")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody WmsWarehouses wmsWarehouses) {
        wmsWarehousesService.edit(wmsWarehouses);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "仓库表-启用")
    @Operation(summary = "仓库表-启用")
    @RequiresPermissions("warehouse:wms_warehouses:edit")
    @RequestMapping(value = "/enable", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> enable(@RequestBody(required = false) WmsWarehouses warehouse) {
        wmsWarehousesService.enable(warehouse == null ? null : warehouse.getId());
        return Result.OK("启用成功!");
    }

    @AutoLog(value = "仓库表-禁用")
    @Operation(summary = "仓库表-禁用")
    @RequiresPermissions("warehouse:wms_warehouses:edit")
    @RequestMapping(value = "/disable", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> disable(@RequestBody(required = false) WmsWarehouses warehouse) {
        wmsWarehousesService.disable(warehouse == null ? null : warehouse.getId());
        return Result.OK("禁用成功!");
    }

    @AutoLog(value = "仓库表-通过id删除")
    @Operation(summary = "仓库表-通过id删除")
    @RequiresPermissions("warehouse:wms_warehouses:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        wmsWarehousesService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "仓库表-批量删除")
    @Operation(summary = "仓库表-批量删除")
    @RequiresPermissions("warehouse:wms_warehouses:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        this.wmsWarehousesService.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "仓库表-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<WmsWarehouses> queryById(@RequestParam(name = "id", required = true) String id) {
        WmsWarehouses wmsWarehouses = wmsWarehousesService.getById(id);
        if (wmsWarehouses == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(wmsWarehouses);
    }

    @RequiresPermissions("warehouse:wms_warehouses:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, WmsWarehouses wmsWarehouses) {
        return super.exportXls(request, wmsWarehouses, WmsWarehouses.class, "仓库表");
    }

    @RequiresPermissions("warehouse:wms_warehouses:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(MultipartHttpServletRequest request) {
        MultipartFile file = request.getFileMap().values().stream().findFirst().orElse(null);
        if (file == null || file.isEmpty()) {
            return Result.error("请选择仓库导入文件");
        }
        ImportParams params = new ImportParams();
        params.setTitleRows(2);
        params.setHeadRows(1);
        // 直接读上传流，避免 AutoPoi 把文件副本写到不可写的 JAR 类路径。
        params.setNeedSave(false);
        List<WmsWarehouses> rows;
        try (InputStream input = file.getInputStream()) {
            rows = ExcelImportUtil.importExcel(input, WmsWarehouses.class, params);
        } catch (Exception e) {
            throw new JeecgBootBizTipException("读取仓库文件失败，请核对表头和格式", e);
        }
        if (rows.isEmpty()) {
            return Result.error("文件中没有仓库数据");
        }
        wmsWarehousesService.saveBatch(rows);
        return Result.OK("文件导入成功！数据行数：" + rows.size());
    }
}
