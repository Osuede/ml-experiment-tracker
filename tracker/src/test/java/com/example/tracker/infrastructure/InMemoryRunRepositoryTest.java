package com.example.tracker.infrastructure;

import com.example.tracker.domain.RunRepository;
import com.example.tracker.domain.RunRepositoryContract;

/** The in-memory adapter must meet the full {@link RunRepositoryContract}, including thread safety. */
class InMemoryRunRepositoryTest extends RunRepositoryContract {

    @Override
    protected RunRepository newRepository() {
        return new InMemoryRunRepository();
    }
}
