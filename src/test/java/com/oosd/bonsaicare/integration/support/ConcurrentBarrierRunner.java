package com.oosd.bonsaicare.integration.support;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

public final class ConcurrentBarrierRunner {

	private ConcurrentBarrierRunner() {
	}

	public record NamedTask<T>(
			String workerName,
			String username,
			List<String> roles,
			Callable<T> action) {

		public NamedTask {
			Objects.requireNonNull(workerName, "Tên worker không được để trống.");
			Objects.requireNonNull(username, "Username không được để trống.");
			roles = List.copyOf(Objects.requireNonNull(roles, "Danh sách role không được để trống."));
			Objects.requireNonNull(action, "Action không được để trống.");
		}
	}

	public record WorkerOutcome<T>(String workerName, T value, Throwable failure) {

		public boolean isSuccess() {
			return failure == null;
		}

		public boolean isFailure() {
			return failure != null;
		}
	}

	public static <T> List<WorkerOutcome<T>> runConcurrently(
			List<NamedTask<T>> tasks,
			Duration timeout) throws InterruptedException {
		Objects.requireNonNull(tasks, "Danh sách tác vụ không được để trống.");
		Objects.requireNonNull(timeout, "Timeout không được để trống.");
		if (tasks.size() < 2) {
			throw new IllegalArgumentException("Cần tối thiểu 2 tác vụ để kiểm thử đồng thời.");
		}

		CountDownLatch readyLatch = new CountDownLatch(tasks.size());
		CountDownLatch startLatch = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(tasks.size());

		try {
			List<Future<WorkerOutcome<T>>> futures = new ArrayList<>(tasks.size());
			for (NamedTask<T> task : tasks) {
				futures.add(executor.submit(() -> executeBehindBarrier(task, readyLatch, startLatch)));
			}

			boolean allReady = readyLatch.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
			if (!allReady) {
				throw new IllegalStateException("Các luồng kiểm thử không sẵn sàng kịp trong " + timeout);
			}
			startLatch.countDown();

			long deadlineNanos = System.nanoTime() + timeout.toNanos();
			List<WorkerOutcome<T>> outcomes = new ArrayList<>(tasks.size());
			for (int i = 0; i < futures.size(); i++) {
				long remainingNanos = Math.max(1L, deadlineNanos - System.nanoTime());
				try {
					outcomes.add(futures.get(i).get(remainingNanos, TimeUnit.NANOSECONDS));
				} catch (ExecutionException ex) {
					outcomes.add(new WorkerOutcome<>(tasks.get(i).workerName(), null, ex.getCause()));
				} catch (Exception ex) {
					outcomes.add(new WorkerOutcome<>(tasks.get(i).workerName(), null, ex));
				}
			}
			return outcomes;
		} finally {
			executor.shutdownNow();
			executor.awaitTermination(5, TimeUnit.SECONDS);
		}
	}

	public static <T> T callAsAuthenticated(String username, List<String> roles, Callable<T> action) throws Exception {
		SecurityContext previousContext = SecurityContextHolder.getContext();
		SecurityContext workerContext = SecurityContextHolder.createEmptyContext();
		List<SimpleGrantedAuthority> authorities = roles.stream()
				.map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
				.map(SimpleGrantedAuthority::new)
				.toList();
		workerContext.setAuthentication(
				new UsernamePasswordAuthenticationToken(username, "N/A", authorities));
		SecurityContextHolder.setContext(workerContext);
		try {
			return action.call();
		} finally {
			if (previousContext == null || previousContext.getAuthentication() == null) {
				SecurityContextHolder.clearContext();
			} else {
				SecurityContextHolder.setContext(previousContext);
			}
		}
	}

	private static <T> WorkerOutcome<T> executeBehindBarrier(
			NamedTask<T> task,
			CountDownLatch readyLatch,
			CountDownLatch startLatch) {
		readyLatch.countDown();
		try {
			startLatch.await();
			T value = callAsAuthenticated(task.username(), task.roles(), task.action());
			return new WorkerOutcome<>(task.workerName(), value, null);
		} catch (Throwable ex) {
			return new WorkerOutcome<>(task.workerName(), null, ex);
		}
	}

}
