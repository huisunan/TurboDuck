package io.github.hsn.turboduck.flow.persistence;

import com.baomidou.mybatisplus.extension.repository.CrudRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowRepositoryTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void exposesCrudRepositoryBeansForAllFlowPersistenceAggregates() {
        Object flowDefinitionRepository = applicationContext.getBean("flowDefinitionRepository");
        Object flowDraftRepository = applicationContext.getBean("flowDraftRepository");
        Object flowVersionRepository = applicationContext.getBean("flowVersionRepository");
        Object flowRuntimeRecordRepository = applicationContext.getBean("flowRuntimeRecordRepository");

        assertThat(flowDefinitionRepository).isInstanceOf(CrudRepository.class);
        assertThat(flowDraftRepository).isInstanceOf(CrudRepository.class);
        assertThat(flowVersionRepository).isInstanceOf(CrudRepository.class);
        assertThat(flowRuntimeRecordRepository).isInstanceOf(CrudRepository.class);
    }
}
