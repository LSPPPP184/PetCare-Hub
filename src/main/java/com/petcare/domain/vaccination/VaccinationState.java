package com.petcare.domain.vaccination;

import com.petcare.domain.VaccinationRecord;
import java.time.LocalDate;

public interface VaccinationState {
    VaccinationStatus checkTime(VaccinationRecord record, LocalDate today);
    VaccinationStatus complete(VaccinationRecord record, LocalDate date);
    VaccinationStatus reschedule(VaccinationRecord record, LocalDate newDate);
    String getName();
    String getLabel();
    boolean canComplete();
    boolean canReschedule();
    default boolean notifiesStatusChange() { return false; }
}
