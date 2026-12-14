package com.learnsmart.storage;

import com.learnsmart.models.StudentRegistry;
import java.util.Optional;

/** Keeps the data in memory only. Used by the scripted demo and the tests. */
public class MemoryDataStore implements DataStore {
    private StudentRegistry saved;
    private int saveCount;

    @Override
    public Optional<StudentRegistry> load() { return Optional.ofNullable(saved); }

    @Override
    public void save(StudentRegistry registry) {
        saved = registry;
        saveCount++;
    }

    public int getSaveCount() { return saveCount; }

    @Override
    public String describe() { return "memory only (nothing is written to disk)"; }
}
