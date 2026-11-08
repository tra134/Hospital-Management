package com.Hospital.api.common.dto;

/** A single labelled value for charts, keeping each label and its value together. */
public record DataPoint(String label, long value) {
}
