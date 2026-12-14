package com.learnsmart.storage;

import com.learnsmart.models.StudentRegistry;
import java.io.IOException;
import java.util.Optional;

/** Where the student profiles are kept between runs. */
public interface DataStore {
    /** The saved profiles, or empty if nothing has been saved yet. */
    Optional<StudentRegistry> load() throws IOException;

    void save(StudentRegistry registry) throws IOException;

    /**
     * Called when load() failed because the data cannot be read. Moves the bad
     * data out of the way and returns a message for the user, or null.
     */
    default String recoverFromUnreadableData() throws IOException { return null; }

    /** A short description of the location, shown to the user. */
    String describe();
}
