package guitarcoach.application

sealed class UseCaseException(override val message: String) : RuntimeException(message)

class InvalidPasswordException : UseCaseException("Wrong password.")

class EmptyJournalException : UseCaseException("The journal has no practice sessions, so nothing was changed.")
