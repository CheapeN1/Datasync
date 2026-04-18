package com.datasync.service;

public interface IdempotencyChecker {

    /**
     * LSN daha önce işlendi mi?
     * @return true ise duplicate — bu event'i atla
     */
    boolean isDuplicate(Long lsn);

    /**
     * LSN'i işlenmiş olarak işaretle.
     */
    void markAsProcessed(Long lsn);
}
