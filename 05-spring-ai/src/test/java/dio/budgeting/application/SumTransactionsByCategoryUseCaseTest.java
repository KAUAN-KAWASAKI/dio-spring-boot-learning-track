package dio.budgeting.application;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SumTransactionsByCategoryUseCaseTest {
    private final InMemoryTransactionRepository repository = new InMemoryTransactionRepository();
    private final SumTransactionsByCategoryUseCase useCase = new SumTransactionsByCategoryUseCase(repository);

    @Test
    void should_sumOnlyTransactionsOfTheCategory() {
        repository.save(new Transaction("Mercado", 8000, Category.GROCERIES));
        repository.save(new Transaction("Feira", 4050, Category.GROCERIES));
        repository.save(new Transaction("Farmácia", 2000, Category.PHARMA));

        var output = useCase.execute(Category.GROCERIES);

        assertThat(output.category()).isEqualTo("GROCERIES");
        assertThat(output.quantity()).isEqualTo(2);
        assertThat(output.total()).isEqualTo(120.50);
    }

    @Test
    void should_returnZero_when_categoryHasNoTransactions() {
        var output = useCase.execute(Category.AUTO);

        assertThat(output.quantity()).isZero();
        assertThat(output.total()).isZero();
    }
}
