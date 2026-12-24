package org.jeecg.modules.wms.warehouse.controller;

import java.util.Arrays;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageLocationsService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;

import org.jeecg.common.system.base.controller.JeecgController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.apache.shiro.authz.annotation.RequiresPermissions;

@Tag(name = "储位表")
@RestController
@RequestMapping("/warehouse/wmsStorageLocations")
@Slf4j
public class WmsStorageLocationsController extends JeecgController<WmsStorageLocations, IWmsStorageLocationsService> {
    @Autowired
    private IWmsStorageLocationsService wmsStorageLocationsService;

    @Operation(summary = "储位表-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<WmsStorageLocations>> queryPageList(WmsStorageLocations wmsStorageLocations,
                                                            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                            HttpServletRequest req) {
        QueryWrapper<WmsStorageLocations> queryWrapper = QueryGenerator.initQueryWrapper(wmsStorageLocations, req.getParameterMap());
        Page<WmsStorageLocations> page = new Page<WmsStorageLocations>(pageNo, pageSize);
        IPage<WmsStorageLocations> pageList = wmsStorageLocationsService.page(page, queryWrapper);
        return Result.OK(pageList);
    }

    @AutoLog(value = "储位表-添加")
    @Operation(summary = "储位表-添加")
    @RequiresPermissions("warehouse:wms_storage_locations:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody WmsStorageLocations wmsStorageLocations) {
        wmsStorageLocationsService.save(wmsStorageLocations);
        return Result.OK("添加成功！");
    }

    @AutoLog(value = "储位表-编辑")
    @Operation(summary = "储位表-编辑")
    @RequiresPermissions("warehouse:wms_storage_locations:edit")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody WmsStorageLocations wmsStorageLocations) {
        wmsStorageLocationsService.updateById(wmsStorageLocations);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "储位表-通过id删除")
    @Operation(summary = "储位表-通过id删除")
    @RequiresPermissions("warehouse:wms_storage_locations:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        wmsStorageLocationsService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "储位表-批量删除")
    @Operation(summary = "储位表-批量删除")
    @RequiresPermissions("warehouse:wms_storage_locations:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        this.wmsStorageLocationsService.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "储位表-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<WmsStorageLocations> queryById(@RequestParam(name = "id", required = true) String id) {
        WmsStorageLocations wmsStorageLocations = wmsStorageLocationsService.getById(id);
        if (wmsStorageLocations == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(wmsStorageLocations);
    }

    @RequiresPermissions("warehouse:wms_storage_locations:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, WmsStorageLocations wmsStorageLocations) {
        return super.exportXls(request, wmsStorageLocations, WmsStorageLocations.class, "储位表");
    }

    @RequiresPermissions("warehouse:wms_storage_locations:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, WmsStorageLocations.class);
    }
}
