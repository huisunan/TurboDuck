package io.github.hsn.turboduck.flow.persistence.repository;

import com.baomidou.mybatisplus.extension.repository.CrudRepository;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import org.springframework.stereotype.Service;

@Service
public class FlowVersionRepository extends CrudRepository<FlowVersionMapper, FlowVersionEntity> {
}
