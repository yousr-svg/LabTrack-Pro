package com.labtrack.exception;

public class ValidationException extends RuntimeException {
  public ValidationException(String s) {
    super(s);
  }

  public static void check(boolean ok, String s) {
    if (!ok) throw new ValidationException(s);
  }
}
