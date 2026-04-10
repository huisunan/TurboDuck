package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * Flow 运行态记录表访问接口。
 */
@Mapper
public interface FlowRuntimeRecordMapper extends BaseMapper<FlowRuntimeRecordEntity> {
}
