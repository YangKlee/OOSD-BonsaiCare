package com.oosd.bonsaicare;

import java.util.TimeZone;

import org.salespointframework.EnableSalespoint;
import org.springframework.boot.SpringApplication;

@EnableSalespoint
public class BonsaicareApplication {

	private static final String DEFAULT_TIME_ZONE = "Asia/Ho_Chi_Minh";

	static {
		TimeZone.setDefault(TimeZone.getTimeZone(DEFAULT_TIME_ZONE));
	}

	public static void main(String[] args) {
		TimeZone.setDefault(TimeZone.getTimeZone(DEFAULT_TIME_ZONE));
		SpringApplication.run(BonsaicareApplication.class, args);
	}

}
