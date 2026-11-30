package com.petcare.domain.appointment;

import com.petcare.domain.Appointment;
import java.util.Set;

public interface AppointmentState {
    AppointmentStatus book(Appointment appointment);
    AppointmentStatus start(Appointment appointment);
    AppointmentStatus finish(Appointment appointment);
    AppointmentStatus cancel(Appointment appointment);
    String getName();
    String getLabel();
    default Set<AppointmentAction> getAllowedActions() { return Set.of(); }
}
