# USIM EFSUME Reader

Офлайн-приложение для чтения файла **`EFsume`** (`DFTELECOM/6F54`) с USIM-карты через PC/SC-совместимый смарт-карт ридер.  
Предназначено для анализа и отладки SIM/USIM-приложений, включая проверку структуры данных и базовую интерпретацию TLV.

---

## Возможности

- Подключение к смарт-карте через **PC/SC API** (Java SmartcardIO).
- Навигация по файловой системе USIM:
  - `SELECT MF` (`3F00`)
  - `SELECT DFTELECOM` (`7F10`)
  - `SELECT EF SUME` (`6F54`)
- Чтение содержимого файла:
  - вывод в HEX-формате
  - базовый TLV-разбор (Alpha Identifier, Icon Identifier и т.д.).
- Обработка ошибок:
  - статус-слова SW (`9000`, `6982` и др.)
  - отсутствие карты или файла.
- Логирование всех шагов (ATR, APDU, SW-коды, результаты разбора).

---

## Примечания

- На большинстве USIM-карт `EFsume` защищён (`READ=ADM`).  
  Без административной аутентификации (ADM PIN) карта вернёт `6982` — Security status not satisfied.
- Для разбора Alpha Identifier используется ISO-8859-1 или UCS2-BE (0x80-префикс).

---

## Требования

- JDK 17+ (проверено на OpenJDK 17 и 21)
- Maven 3.8+
- PC/SC-совместимый смарт-карт ридер
- Установленные драйверы ридера (Windows/Linux/macOS)
- Поддержка Java SmartcardIO (`javax.smartcardio`) в вашей JVM

---

## Сборка и запуск

```bash
# Проверить версию Maven и JDK
mvn -v

# Сборка
mvn package

# Запуск
java -jar target/usim-efsume-reade-1.0.jar
