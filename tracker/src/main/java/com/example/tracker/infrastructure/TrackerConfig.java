package com.example.tracker.infrastructure;

import com.example.tracker.domain.MetricNameValidator;
import com.example.tracker.domain.MetricPresenceValidator;
import com.example.tracker.domain.MetricRangeValidator;
import com.example.tracker.domain.MetricRuleFactory;
import com.example.tracker.domain.NameValidator;
import com.example.tracker.domain.RunRanker;
import com.example.tracker.domain.RunRepository;
import com.example.tracker.domain.RunValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring wiring for the domain objects, which carry no Spring annotations themselves.
 * The exporters and NewBestNotifier are components and are picked up automatically, so a new
 * report format is a new class with no change here.
 */
@Configuration
public class TrackerConfig {

    @Bean
    public MetricRuleFactory metricRuleFactory() {
        return new MetricRuleFactory();
    }

    /** Compares runs with each metric's own rule; TrackingService uses it to rank and find bests. */
    @Bean
    public RunRanker runRanker(MetricRuleFactory rules) {
        return new RunRanker(rules);
    }

    /** Pattern: Chain of Responsibility. Links the validators in the order of spec section 4. */
    @Bean
    public RunValidator runValidator(MetricRuleFactory rules) {
        RunValidator chain = new NameValidator();
        chain.setNext(new MetricPresenceValidator())
                .setNext(new MetricNameValidator(rules))
                .setNext(new MetricRangeValidator(rules));
        return chain;
    }

    /** Pattern: Decorator over Port and Adapter. Auditing wraps the in-memory store. */
    @Bean
    public RunRepository runRepository() {
        return new AuditingRunRepository(new InMemoryRunRepository());
    }
}
