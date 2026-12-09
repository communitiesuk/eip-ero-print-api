package uk.gov.dluhc.printapi.testsupport.testdata

import org.apache.commons.lang3.RandomStringUtils
import org.bson.types.ObjectId
import uk.gov.dluhc.printapi.testsupport.replaceSpacesWith
import uk.gov.dluhc.printapi.testsupport.testdata.DataFaker.Companion.faker
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit.SECONDS

fun aValidEroId() = "${faker.address().city().lowercase()}-city-council"

fun anotherValidEroId(refEroId: String): String {
    while (true) {
        val eroId = aValidEroId()

        if (eroId != refEroId) {
            return eroId
        }
    }
}

fun aValidEroName(): String = faker.address().city()

fun aValidLocalAuthorityName(): String = faker.address().city()

fun getRandomGssCode() = "E${RandomStringUtils.secure().nextNumeric(8)}"

fun getRandomGssCodeList() = listOf(getRandomGssCode())

/**
 * Returns a string that represents a mongodb id ([ObjectId](https://www.mongodb.com/docs/manual/reference/method/ObjectId/))
 * which are 24 character wide hex strings.
 */
fun getAMongoDbId(): String = ObjectId().toHexString()

fun aValidRequestId(): String = getAMongoDbId()

fun aValidRequestDateTime(): Instant = Instant.now().truncatedTo(SECONDS)

fun aValidVacNumber(): String = RandomStringUtils.secure().nextAlphanumeric(20)

fun aValidVacVersion(): String = RandomStringUtils.secure().nextAlphanumeric(20)

fun aValidSourceReference(): String = getAMongoDbId()

fun aValidApplicationReference(): String = "V${RandomStringUtils.secure().nextAlphabetic(9).uppercase()}"

fun aValidElectoralRollNumber(): String = "${RandomStringUtils.secure().nextAlphabetic(4)}-${
    RandomStringUtils.secure().nextNumeric(8)
}" // no specific format. "Special" characters allowed

fun aValidApplicationReceivedDateTime(): Instant = Instant.now().truncatedTo(SECONDS)

fun aValidIssuingAuthority(): String = aValidLocalAuthorityName()

fun aValidIssueDate(): LocalDate = LocalDate.now()

fun aValidOnDate(): LocalDate = LocalDate.now()

fun aValidGeneratedDateTime(): OffsetDateTime = OffsetDateTime.now()

fun aValidSuggestedExpiryDate(): LocalDate = LocalDate.now().plusYears(10)

fun aValidFirstName(): String = faker.name().firstName()

fun aValidSurname(): String = faker.name().lastName()

fun aValidUserId(): String = faker.credentials().username()

fun aValidDeliveryName(): String = faker.name().fullName()

fun aValidAddressStreet(): String = faker.address().streetName()

fun aValidAddressPostcode(): String = faker.address().postcode()

fun aValidPhoneNumber(): String = faker.phoneNumber().cellPhone()

fun anotherValidPhoneNumber(): String = faker.phoneNumber().phoneNumber()

fun aValidEmailAddress(): String = "contact@${aValidEroName().replaceSpacesWith("-")}.gov.uk"

fun anotherValidEmailAddress(): String = "info@${aValidEroName().replaceSpacesWith("-")}.gov.uk"

fun aValidWebsite(): String = "https://${aValidEroName().replaceSpacesWith("-")}.gov.uk"

fun aValidPrintRequestStatusEventDateTime(): Instant = Instant.now().truncatedTo(SECONDS)

fun aValidEventMessage(): String = faker.lorem().maxLengthSentence(255)
