package com.petcare.domain.appointment;

public final class DoneState extends AbstractAppointmentState {
    public String getName() { return "DONE"; }
    public String getLabel() { return "Hoàn tất"; }
}
