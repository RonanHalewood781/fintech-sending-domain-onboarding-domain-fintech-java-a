#!/bin/sh
set -eu
rm -rf target/classes target/test-classes
mkdir -p target/classes target/test-classes
javac -d target/classes $(find src/main/java -name '*.java' | sort)
javac -cp target/classes -d target/test-classes $(find src/test/java -name '*.java' | sort)
java -cp target/classes:target/test-classes dev.infrai.fintech.service.PaymentNotificationPolicyTest
