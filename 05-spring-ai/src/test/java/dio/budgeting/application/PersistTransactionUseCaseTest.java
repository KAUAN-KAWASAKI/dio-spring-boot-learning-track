package dio.budgeting.application;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.InvalidTransactionException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PersistTransactionUseCaseTest {
    private final InMemoryTransactionRepository repository = new InMemoryTransactionRepository();
    private final PersistTransactionUseCase useCase = new PersistTransactionUseCase(repository);

    @Test
    void should_saveTransaction_when_inputIsValid() {
        var output = useCase.execute(new PersistTransactionInput("Remédio", 4000, Category.PHARMA));

        assertThat(output.value()).isEqualTo(40.0);
        assertThat(repository.findAllByCategory(Category.PHARMA)).hasSize(1);
    }

    @Test
    void should_notSave_when_inputIsInvalid() {
        assertThatThrownBy(() -> useCase.execute(new PersistTransactionInput("Remédio", 0, Category.PHARMA)))
                .isInstanceOf(InvalidTransactionException.class);

        assertThat(repository.findAllByCategory(Category.PHARMA)).isEmpty();
    }
}
