FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY . .
RUN javac Product.java ExpiryManager.java Main.java
CMD ["java", "Main"]
