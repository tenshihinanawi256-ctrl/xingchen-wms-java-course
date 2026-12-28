package org.jeecg.modules.wms.inorder.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.Logical;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.wms.inorder.entity.WmsReceiveTask;
import org.jeecg.modules.wms.inorder.service.ReceiveTaskService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "入库单-收货派单")
@RestController
@RequestMapping("/inorder/receiveTasks")
@RequiredArgsConstructor
public class ReceiveTasksController {
    private final ReceiveTaskService tasks;

    public record Assignment(List<String> orderIds, String operator) {}

    @AutoLog("入库单-创建收货任务")
    @RequiresPermissions("inorder:receive_task:add")
    @PostMapping("/add")
    public Result<Integer> add(@RequestBody Assignment request) {
        return Result.OK("创建收货任务成功", tasks.create(request.orderIds(), request.operator()));
    }

    @RequiresPermissions(value = {"inorder:receive_task:add", "inorder:receive_task:addRecords"}, logical = Logical.OR)
    @GetMapping("/list")
    public Result<IPage<WmsReceiveTask>> list(WmsReceiveTask filter,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.OK(tasks.list(new Page<>(pageNo, pageSize), filter));
    }
}
