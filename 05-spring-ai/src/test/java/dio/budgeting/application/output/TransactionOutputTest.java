package dio.budgeting.application.output;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionOutputTest {

    @Test
    void should_convertCentsToReais() {
        var transaction = new Transaction("Mercado", 8050, Category.GROCERIES);

        var output = TransactionOutput.from(transaction);

        assertThat(output.value()).isEqualTo(80.50);
    }
}
