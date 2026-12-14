package com.expensetracker.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.expensetracker.configuration.SecurityUtils;
import com.expensetracker.dao.ExpenseDao;
import com.expensetracker.dao.UserDao;
import com.expensetracker.dto.ResponseStructure;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;
import com.expensetracker.enums.Categories;
import com.expensetracker.enums.Roles;
import com.expensetracker.exception.UnauthorizedAccessException;
import com.expensetracker.exception.UserNotFoundException;

@Service
public class ReportService {

	@Autowired
	private ExpenseDao expenseDao;

	@Autowired
	private UserDao userDao;

	@Autowired
	private SecurityUtils securityUtils;

	private void checkAccessAndUser(Long userId) {
		User caller = securityUtils.getCurrentUser();
		if (caller.getRole() != Roles.ADMIN && !caller.getId().equals(userId)) {
			throw new UnauthorizedAccessException("Access denied: you can only view your own reports");
		}
		if (userDao.getUserById(userId) == null) {
			throw new UserNotFoundException("User not found with id: " + userId);
		}
	}

	// Total expense
	public ResponseEntity<ResponseStructure<BigDecimal>> getTotalExpense(Long userId) {
		checkAccessAndUser(userId);
		ResponseStructure<BigDecimal> response = new ResponseStructure<>();
		BigDecimal total = expenseDao.getTotalExpenseByUser(userId);
		response.setStatusCode(HttpStatus.OK.value());
		response.setMessage("Total expense fetched successfully");
		response.setData(total);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	// Weekly report
	public ResponseEntity<ResponseStructure<List<Expense>>> getWeeklyReport(Long userId) {
		checkAccessAndUser(userId);
		ResponseStructure<List<Expense>> response = new ResponseStructure<>();
		List<Expense> expenses = expenseDao.getWeeklyExpenses(userId);
		BigDecimal total = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
		response.setStatusCode(HttpStatus.OK.value());
		response.setMessage("Weekly total: ₹" + total);
		response.setData(expenses);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	// Monthly report
	public ResponseEntity<ResponseStructure<List<Expense>>> getMonthlyReport(Long userId, int month, int year) {
		checkAccessAndUser(userId);
		if (month < 1 || month > 12) {
			throw new IllegalArgumentException("Month must be between 1 and 12");
		}
		ResponseStructure<List<Expense>> response = new ResponseStructure<>();
		List<Expense> expenses = expenseDao.getMonthlyExpenses(userId, month, year);
		BigDecimal total = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
		response.setStatusCode(HttpStatus.OK.value());
		response.setMessage("Monthly total: ₹" + total);
		response.setData(expenses);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	// Yearly report
	public ResponseEntity<ResponseStructure<List<Expense>>> getYearlyReport(Long userId, int year) {
		checkAccessAndUser(userId);
		ResponseStructure<List<Expense>> response = new ResponseStructure<>();
		List<Expense> expenses = expenseDao.getYearlyExpenses(userId, year);
		BigDecimal total = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
		response.setStatusCode(HttpStatus.OK.value());
		response.setMessage("Yearly total: ₹" + total);
		response.setData(expenses);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	// Category wise report
	public ResponseEntity<ResponseStructure<List<Expense>>> getCategoryReport(Long userId, String category) {
		checkAccessAndUser(userId);
		if (category == null || category.isBlank()) {
			throw new IllegalArgumentException("Category is required");
		}
		try {
			Categories.valueOf(category.trim().toUpperCase());
		} catch (IllegalArgumentException ex) {
			throw new IllegalArgumentException("Invalid category: " + category);
		}
		ResponseStructure<List<Expense>> response = new ResponseStructure<>();
		List<Expense> expenses = expenseDao.getExpenseByCategory(userId, category);
		BigDecimal total = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
		response.setStatusCode(HttpStatus.OK.value());
		response.setMessage("Category (" + category + ") total: ₹" + total);
		response.setData(expenses);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}
}
