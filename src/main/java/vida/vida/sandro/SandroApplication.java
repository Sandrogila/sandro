package vida.vida.sandro;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import vida.vida.sandro.service.BookService;



@Slf4j
@RequiredArgsConstructor
@SpringBootApplication
public class SandroApplication {

	   @Value("${books.auto-scan:false}")
    private boolean autoScan;
	public static void main(String[] args) {
		SpringApplication.run(SandroApplication.class, args);
	}
    @Bean
    public CommandLineRunner initializeLibrary(BookService bookService) {
        return args -> {
            if (autoScan) {
                log.info("**************************************************");
                log.info("  AUTO-SCAN ATIVADO - Indexando biblioteca...");
                log.info("***************************************************");
                
                try {
                    int booksFound = bookService.scanLibrary();
                    log.info(" {} livros encontrados e indexados!", booksFound);
                } catch (Exception e) {
                    log.error(" Erro ao escanear biblioteca: {}", e.getMessage());
                    log.error("Verifique se o caminho está correto no application.properties");
                }
                
                log.info("*****************************************************");
            } else {
                log.info("Auto-scan desativado. Use POST /api/books/scan para indexar manualmente.");
            }
        };
    }
}