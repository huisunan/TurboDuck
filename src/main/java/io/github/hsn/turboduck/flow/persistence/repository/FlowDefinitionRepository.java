package io.github.hsn.turboduck.flow.persistence.repository;

import com.baomidou.mybatisplus.extension.repository.CrudRepository;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import org.springframework.stereotype.Service;

@Service
public class FlowDefinitionRepository extends CrudRepository<FlowDefinitionMapper, FlowDefinitionEntity> {
}
