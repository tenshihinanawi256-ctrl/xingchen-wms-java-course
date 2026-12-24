package org.jeecg.modules.wms.goods.service.impl;

import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.mapper.WmsCargoOwnersMapper;
import org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 货主表
 * @Author: jeecg-boot
 * @Date: 2026-12-24
 * @Version: V1.0
 */
@Service
public class WmsCargoOwnersServiceImpl extends ServiceImpl<WmsCargoOwnersMapper, WmsCargoOwners> implements IWmsCargoOwnersService {

    /**
     * Redis 操作工具类,由spring 容器自动注入,用于生成递增的货主序号
     */
    @Autowired
    private RedisUtil redisUtil;

    /**
     * 新增货主。
     * 保存前自动生成货主编码，再将货主信息写入数据库。
     * 方法执行过程中发生异常时，回滚数据库事务。
     *
     * @param wmsCargoOwners 待新增的货主信息
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void add(WmsCargoOwners wmsCargoOwners) {
        // 调用编码生成方法，并将生成的编码设置到货主对象中
        wmsCargoOwners.setOwnerCode(generateOwnerCode());
        // 使用 MyBatis-Plus 提供的 save 方法，将货主信息保存到数据库
        save(wmsCargoOwners);
    }

    /**
     * 生成货主编码。
     * 编码规则为"C + 至少 5 位的递增序号"，例如 C00001、C00012。
     * Redis 中的 WMS_CARGO_OWNERS_CODE 键用于保存当前序号。
     *
     * @return 生成的货主编码；Redis 操作失败时返回编码前缀 C
     */
    @Override
    public String generateOwnerCode() {
        // 设置货主编码的固定前缀
        String code = "C";
        try {
            // 将 Redis 中指定键的值原子自增 1，并获取自增后的序号
            // %05d 表示将序号格式化为至少 5 位，不足 5 位时在左侧补 0
            code += String.format("%05d", redisUtil.incr("WMS_CARGO_OWNERS_CODE", 1));
        } catch (Exception e) {
            // Redis 连接或自增操作失败时，打印异常堆栈信息
            e.printStackTrace();
        }
        // 返回拼接完成的货主编码
        return code;
    }
}
