package com.expensetracker.configuration;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Value("${app.upload.dir:uploads/profile-photos}")
	private String uploadDir;

	@Override
	public void addViewControllers(ViewControllerRegistry registry) {
		// Map clean URLs to HTML files
		registry.addViewController("/expense-tracker").setViewName("forward:/index.html");
		registry.addViewController("/login").setViewName("forward:/login.html");
		registry.addViewController("/register").setViewName("forward:/register.html");
		registry.addViewController("/dashboard").setViewName("forward:/dashboard.html");
		registry.addViewController("/add-expense").setViewName("forward:/add-expense.html");
		registry.addViewController("/view-expense").setViewName("forward:/view-expense.html");
		registry.addViewController("/reports").setViewName("forward:/reports.html");
		registry.addViewController("/change-password").setViewName("forward:/change-password.html");
		registry.addViewController("/reset-password").setViewName("forward:/reset-password.html");
		registry.addViewController("/admin-dashboard").setViewName("forward:/admin-dashboard.html");
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
		String location = uploadPath.toUri().toString();
		if (!location.endsWith("/")) {
			location += "/";
		}
		registry.addResourceHandler("/uploads/profile-photos/**").addResourceLocations(location);
		registry.addResourceHandler("/**").addResourceLocations("classpath:/static/");
	}
}
