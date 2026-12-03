package es.upm.grise.subscriptionService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

import es.upm.grise.subscriptionService.exceptions.ExistingUserException;
import es.upm.grise.subscriptionService.exceptions.NonExistingUserException;
import es.upm.grise.subscriptionService.exceptions.NullUserException;
import es.upm.grise.subscriptionService.exceptions.UserDoesNotHaveEmailException;

class SubscriptionServiceTest {

	@Test
	public void constructorInitializesSubscribers() {
		SubscriptionService service = new SubscriptionService(null);

		assertEquals(0, service.getSubscribers().size());
	}

	@Test
	public void addValidSubscriber()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException {
		SubscriptionService service = new SubscriptionService(null);
		User user = new User(Delivery.EMAIL, "usuario@example.com");

		service.addSubscriber(user);

		assertEquals(1, service.getSubscribers().size());
		assertEquals(user, service.getSubscribers().iterator().next());
	}

	@Test
	public void addNullUserThrowsException() {
		SubscriptionService service = new SubscriptionService(null);

		assertThrows(NullUserException.class, () -> service.addSubscriber(null));
	}

	@Test
	public void addExistingSubscriberThrowsException()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException {
		SubscriptionService service = new SubscriptionService(null);
		User user = new User(Delivery.EMAIL, "usuario@example.com");
		service.addSubscriber(user);

		assertThrows(ExistingUserException.class, () -> service.addSubscriber(user));
	}

	@Test
	public void addSubscriberWithoutEmailThrowsException() {
		SubscriptionService service = new SubscriptionService(null);
		User user = new User(Delivery.EMAIL, null);

		assertThrows(UserDoesNotHaveEmailException.class, () -> service.addSubscriber(user));
	}

	@Test
	public void addLocalSubscriberWithoutEmailIsAllowed()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException {
		SubscriptionService service = new SubscriptionService(null);
		User user = new User(Delivery.LOCAL, null);

		service.addSubscriber(user);

		assertEquals(1, service.getSubscribers().size());
	}

	@Test
	public void removeSubscriber()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException,
			NonExistingUserException {
		SubscriptionService service = new SubscriptionService(null);
		User user = new User(Delivery.EMAIL, "usuario@example.com");
		service.addSubscriber(user);

		service.removeSubscriber(user);

		assertEquals(0, service.getSubscribers().size());
	}

	@Test
	public void removeNullUserThrowsException() {
		SubscriptionService service = new SubscriptionService(null);

		assertThrows(NullUserException.class, () -> service.removeSubscriber(null));
	}

	@Test
	public void removeNonExistingUserThrowsException() {
		SubscriptionService service = new SubscriptionService(null);
		User user = new User(Delivery.EMAIL, "usuario@example.com");

		assertThrows(NonExistingUserException.class, () -> service.removeSubscriber(user));
	}

	@Test
	public void sendMessageStoresMessageForLocalUser()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException {
		EmailService emailService = mock(EmailService.class);
		SubscriptionService service = new SubscriptionService(emailService);
		User user = mock(User.class);
		Message message = new Message(1, "Mensaje de prueba");
		org.mockito.Mockito.when(user.getDelivery()).thenReturn(Delivery.LOCAL);
		org.mockito.Mockito.when(user.getEmail()).thenReturn("local@example.com");
		service.addSubscriber(user);

		service.sendMessage(message);

		verify(user).saveMessage(message);
		verify(emailService, never()).sendMessage(any(User.class), any(Message.class));
	}

	@Test
	public void sendMessageSendsMessageForEmailUser()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException {
		EmailService emailService = mock(EmailService.class);
		SubscriptionService service = new SubscriptionService(emailService);
		User user = new User(Delivery.EMAIL, "usuario@example.com");
		Message message = new Message(1, "Mensaje de prueba");
		service.addSubscriber(user);

		service.sendMessage(message);

		verify(emailService).sendMessage(eq(user), eq(message));
	}

	@Test
	public void sendMessageStoresWarningForDoNotDeliverUser()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException {
		EmailService emailService = mock(EmailService.class);
		SubscriptionService service = new SubscriptionService(emailService);
		User user = mock(User.class);
		Message message = new Message(1, "Mensaje de prueba");
		org.mockito.Mockito.when(user.getDelivery()).thenReturn(Delivery.DO_NOT_DELIVER);
		org.mockito.Mockito.when(user.getEmail()).thenReturn("usuario@example.com");
		service.addSubscriber(user);

		service.sendMessage(message);

		verify(user).saveMessage(any(Message.class));
		verify(emailService, never()).sendMessage(any(User.class), any(Message.class));
	}

	@Test
	public void sendMessageReturnsNumberOfDiscardedMessages()
			throws NullUserException, ExistingUserException, UserDoesNotHaveEmailException {
		SubscriptionService service = new SubscriptionService(mock(EmailService.class));
		User user = mock(User.class);
		org.mockito.Mockito.when(user.getDelivery()).thenReturn(Delivery.DO_NOT_DELIVER);
		org.mockito.Mockito.when(user.getEmail()).thenReturn("usuario@example.com");
		service.addSubscriber(user);

		int discardedMessages = service.sendMessage(new Message(1, "Mensaje de prueba"));

		assertEquals(1, discardedMessages);
	}
}
