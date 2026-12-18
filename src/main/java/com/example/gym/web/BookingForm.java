package com.example.gym.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;

public class BookingForm {
    private static final String TIME_FORMAT = "(?:[01][0-9]|2[0-3]):[0-5][0-9]";

    @NotNull(message = "Choose a member.")
    private Long memberId;

    @NotNull(message = "Choose a room.")
    private Long roomId;

    @NotNull(message = "Choose a date.")
    private LocalDate date;

    @NotNull(message = "Enter a start time.")
    @Pattern(regexp = TIME_FORMAT, message = "Enter a start time in HH:MM format.")
    private String startTime;

    @NotNull(message = "Enter an end time.")
    @Pattern(regexp = TIME_FORMAT, message = "Enter an end time in HH:MM format.")
    private String endTime;

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }
}
