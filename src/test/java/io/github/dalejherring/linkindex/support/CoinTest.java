package io.github.dalejherring.linkindex.support;

import io.github.dalejherring.linkindex.web.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Bitcoin and Ethereum examples are the published ones (genesis block, BIP 173/350, EIP-55). The Litecoin ones were made from a hash nobody holds a key for. */
class CoinTest {

    @ParameterizedTest
    @CsvSource({
            "BTC, 1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa",
            "BTC, 3J98t1WpEZ73CNmQviecrnyiWrnqRhWNLy",
            "BTC, bc1qar0srrr7xfkvy5l643lydnw9re59gtzzwf5mdq",
            "BTC, BC1QW508D6QEJXTDG4Y5R3ZARVARY0C5XW7KV8F3T4",
            "BTC, bc1p0xlxvlhemja6c4dqv22uapctqupfhlxm9h8z3k2e72q4k9hcz7vqzk5jj0",
            "ETH, 0x5aAeb6053F3E94C9b9A09f33669435E7Ef1BeAed",
            "ETH, 0xfB6916095ca1df60bB79Ce92cE3Ea74c37c5d359",
            "ETH, 0xD1220A0cf47c7B9Be7A2E6BA89F429762e7b9aDb",
            "LTC, LYSP6FegXxSak9ufqZivXetGjkdMD2UnkG",
            "LTC, MM7b4UFFxKNLP2BqtQPZVuRqzm9EcHvWmq",
            "LTC, ltc1qjre45vkrz9rqzra26ynjp3kpd6uulp74y90y5s",
            "LTC, ltc1pjre45vkrz9rqzra26ynjp3kpd6uulp745zak85e708hkrtwmx6dsc5d7dv",
    })
    void realAddressesPassAndAnyWrongCharacterFails(Coin coin, String address) {
        assertThat(coin.check("  " + address + "\n")).isEqualTo(address);
        for (int i = 0; i < address.length(); i++) {
            char other = address.charAt(i) == '2' ? '3' : '2';
            String typo = address.substring(0, i) + other + address.substring(i + 1);
            assertThatThrownBy(() -> coin.check(typo)).as(typo).isInstanceOf(ApiException.class);
        }
        assertThatThrownBy(() -> coin.check(address.substring(0, address.length() - 1))).isInstanceOf(ApiException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "ETH, 1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa",
            "LTC, 1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa",
            "LTC, bc1qar0srrr7xfkvy5l643lydnw9re59gtzzwf5mdq",
            "BTC, 0x5aAeb6053F3E94C9b9A09f33669435E7Ef1BeAed",
            "BTC, mipcBbFg9gMiCh81Kj8tqqdgoZub1ZJRfn",
            "BTC, tb1qw508d6qejxtdg4y5r3zarvary0c5xw7kxpjzsx",
            "BTC, bc1p0xlxvlhemja6c4dqv22uapctqupfhlxm9h8z3k2e72q4k9hcz7vqh2y7hd",
            "BTC, 1111111111111111111111111",
            "BTC, <script>alert(1)</script>",
            "ETH, vitalik.eth",
            "ETH, 0x5aaeb6053f3e94c9b9a09f33669435e7ef1beaed",
    })
    void otherCoinsTestNetworksAndNonsenseFail(Coin coin, String address) {
        assertThatThrownBy(() -> coin.check(address)).isInstanceOf(ApiException.class)
                .hasMessageNotContaining(address);
    }

    /** All of these are published examples, never real keys. */
    @ParameterizedTest
    @ValueSource(strings = {
            "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about",
            "1. legal 2. winner 3. thank 4. year 5. wave 6. sausage 7. worth",
            "5HueCGU8rMjxEXxiPuD5BDku4MkFqeZyd4dZ1jvhTVqvbTLvyTJ",
            "KwdMAjGmerYanjeui5SHS7JkmpZvVipYvB2LJGU1ZxJwYvP98617",
            "0x0000000000000000000000000000000000000000000000000000000000000001",
            "0000000000000000000000000000000000000000000000000000000000000001",
            "xprv9s21ZrQH143K3QTDL4LXw2F7HEK3wJUD2nW2nRk4stbPy6cq3jPPqjiChkVvvNKmPGJxWUtg6LnF5kejMRNNU3TGtRBeJgk33yuGBxrMPHi",
            "xpub661MyMwAqRbcFtXgS5sYJABqqG9YLmC4Q1Rdap9gSE8NqtwybGhePY2gZ29ESFjqJoCu1Rupje8YtGqsefD265TMg7usUDFdp6W1EGMcet8",
    })
    void privateKeysAndRecoveryPhrasesAreRefusedWithoutRepeatingThem(String secret) {
        for (Coin coin : Coin.values()) {
            assertThatThrownBy(() -> coin.check(secret)).isInstanceOf(ApiException.class)
                    .hasMessage(Coin.SECRET).hasMessageNotContaining(secret);
        }
    }

    @ParameterizedTest
    @EnumSource(Coin.class)
    void emptyMeansNotSet(Coin coin) {
        assertThat(coin.check("  ")).isEmpty();
    }

    @Test
    void anEthereumAddressInOneCaseSaysWhy() {
        assertThatThrownBy(() -> Coin.ETH.check("0x5aaeb6053f3e94c9b9a09f33669435e7ef1beaed"))
                .hasMessageContaining("can't be caught");
    }
}
