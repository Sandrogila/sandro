package vida.vida.sandro.controllers;

import lombok.RequiredArgsConstructor;
import vida.vida.sandro.dto.BookResponse;
import vida.vida.sandro.service.BookService;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/books*")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BookController {
    
    private final BookService bookService;
    
    /**
     * Escaneia a pasta de livros e indexa todos encontrados
     */
    @PostMapping("/scan")
    public ResponseEntity<Map<String, Object>> scanLibrary() {
        int booksFound = bookService.scanLibrary();
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Biblioteca escaneada com sucesso!");
        response.put("booksFound", booksFound);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Re-escaneia a biblioteca (remove ausentes e adiciona novos)
     */
    @PostMapping("/rescan")
    public ResponseEntity<Map<String, Object>> rescanLibrary() {
        int booksFound = bookService.rescanLibrary();
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Re-scan concluído!");
        response.put("totalBooks", booksFound);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Lista todos os livros indexados
     */
    @GetMapping
    public ResponseEntity<List<BookResponse>> getAllBooks() {
        return ResponseEntity.ok(bookService.getAllBooks());
    }
    
    /**
     * Busca livros por título
     */
    @GetMapping("/search")
    public ResponseEntity<List<BookResponse>> searchBooks(@RequestParam String q) {
        return ResponseEntity.ok(bookService.searchBooks(q));
    }
    
    /**
     * Obtém detalhes de um livro específico
     */
    @GetMapping("/{id}")
    public ResponseEntity<BookResponse> getBookById(@PathVariable Long id) {
        return ResponseEntity.ok(bookService.getBookById(id));
    }
    
    /**
     * Faz streaming do livro para leitura online
     */
    @GetMapping("/{id}/stream")
    public ResponseEntity<Resource> streamBook(@PathVariable Long id) {
        Resource resource = bookService.loadBookAsResource(id);
        BookResponse book = bookService.getBookById(id);
        
        String contentType = book.getFileType().equals("PDF") 
                ? "application/pdf" 
                : "application/epub+zip";
        
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "inline; filename=\"" + book.getFileName() + "\"")
                .body(resource);
    }
    
    /**
     * Download do livro
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadBook(@PathVariable Long id) {
        Resource resource = bookService.loadBookAsResource(id);
        BookResponse book = bookService.getBookById(id);
        
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "attachment; filename=\"" + book.getFileName() + "\"")
                .body(resource);
    }
    
    /**
     * Deleta um livro (remove arquivo e registro)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Livro deletado com sucesso!");
        
        return ResponseEntity.ok(response);
    }
}