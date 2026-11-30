package com.petcare.domain.appointment;

public final class CancelledState extends AbstractAppointmentState {
    public String getName() { return "CANCELLED"; }
    public String getLabel() { return "Đã hủy"; }
}
