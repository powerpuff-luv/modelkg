package com.arvdepresov.modelkg.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.hc.client5.http.auth.AuthScope;
import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.apache.hc.client5.http.classic.methods.HttpDelete;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.StringEntity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

@Slf4j
public class VirtuosoUploader {

    public static void uploadTurtle(String ttlFilePath, String graphUri, String endpoint, String user, String password) {
        clearGraph(graphUri, endpoint, user, password);

        String ttlData;
        try {
            ttlData = Files.readString(Paths.get(ttlFilePath));
        } catch (IOException e) {
            throw new RuntimeException("Не удалось прочитать Turtle-файл", e);
        }

        BasicCredentialsProvider credsProvider = new BasicCredentialsProvider();
        credsProvider.setCredentials(new AuthScope(null, -1),
                new UsernamePasswordCredentials(user, password.toCharArray()));

        try (CloseableHttpClient client = HttpClients.custom()
                .setDefaultCredentialsProvider(credsProvider).build()) {
            HttpPost httpPost = new HttpPost(endpoint + "?graph-uri=" + graphUri);
            httpPost.setHeader("Content-Type", "application/x-turtle");
            httpPost.setEntity(new StringEntity(ttlData, ContentType.parse("application/x-turtle")));

            try (CloseableHttpResponse response = client.execute(httpPost)) {
                int status = response.getCode();
                log.info("Загрузка завершена. Код ответа: {}", status);
                if (status >= 400) {
                    String errorBody = IOUtils.toString(response.getEntity().getContent(), StandardCharsets.UTF_8);
                    log.error(errorBody);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Ошибка при загрузке в Virtuoso", e);
        }
    }

    private static void clearGraph(String graphUri, String endpoint, String user, String password) {
        BasicCredentialsProvider credsProvider = new BasicCredentialsProvider();
        credsProvider.setCredentials(new AuthScope(null, -1),
                new UsernamePasswordCredentials(user, password.toCharArray()));

        try (CloseableHttpClient client = HttpClients.custom()
                .setDefaultCredentialsProvider(credsProvider).build()) {
            HttpDelete delete = new HttpDelete(endpoint + "?graph-uri=" + graphUri);
            try (CloseableHttpResponse response = client.execute(delete)) {
                int status = response.getCode();
                if (status == 200 || status == 204 || status == 404) {
                    log.info("Предыдущие данные удалены. Код ответа: {}", status);
                } else {
                    log.error("Ошибка во время удаления данных. Код ответа: {}", status);
                }
            }
        } catch (IOException e) {
            log.error("Ошибка при очистке графа: {}", e.getMessage());
        }
    }
}