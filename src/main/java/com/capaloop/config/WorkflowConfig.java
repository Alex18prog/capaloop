package com.capaloop.config;

import com.capaloop.workflow.CapaWorkflow;
import com.capaloop.workflow.NonConformanceWorkflow;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registra las dos maquinas de estados de la Fase 1 como beans de Spring
 * para que los servicios y los guards de seguridad las puedan inyectar.
 * Deliberadamente no se anota CapaWorkflow/NonConformanceWorkflow
 * directamente con @Component: esas clases se dejan tal cual las definio
 * la Fase 1 (siguen instanciandose con "new" en sus tests), y este es el
 * unico punto de la Fase 2 que las conecta al contenedor.
 */
@Configuration
public class WorkflowConfig {

    @Bean
    public CapaWorkflow capaWorkflow() {
        return new CapaWorkflow();
    }

    @Bean
    public NonConformanceWorkflow nonConformanceWorkflow() {
        return new NonConformanceWorkflow();
    }
}
