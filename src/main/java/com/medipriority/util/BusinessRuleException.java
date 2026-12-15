package com.medipriority.util;

import jakarta.ejb.ApplicationException;

/** Thrown when a business rule is violated. rollback=true: the transaction is cancelled, the caller still receives this exact exception. */
@ApplicationException(rollback = true) //impose l'annulation de la transaction
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
