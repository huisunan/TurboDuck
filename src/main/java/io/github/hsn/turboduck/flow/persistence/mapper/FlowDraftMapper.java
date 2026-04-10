package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * Flow 草稿表访问接口。
 */
@Mapper
public interface FlowDraftMapper extends BaseMapper<FlowDraftEntity> {
}
