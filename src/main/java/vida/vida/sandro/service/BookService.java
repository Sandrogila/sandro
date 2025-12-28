package vida.vida.sandro.service;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import vida.vida.sandro.Entity.Book;
import vida.vida.sandro.dto.BookResponse;
import vida.vida.sandro.exception.BookNotFoundException;
import vida.vida.sandro.exception.FileStorageException;
import vida.vida.sandro.repository.BookRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookService {
    
    private final BookRepository bookRepository;
    
    @Value("${books.library.path}")
    private String libraryPath;
    
    /**
     * Escaneia a pasta de livros e indexa todos os PDFs e EPUBs encontrados
     */
    public int scanLibrary() {
        log.info("Iniciando varredura da biblioteca: {}", libraryPath);
        
        Path libraryDir = Paths.get(libraryPath);
        if (!Files.exists(libraryDir)) {
            throw new FileStorageException("Diretório não encontrado: " + libraryPath);
        }
        
        int booksFound = 0;
        
        try {
            Files.walkFileTree(libraryDir, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String fileName = file.getFileName().toString().toLowerCase();
                    
                    if (fileName.endsWith(".pdf") || fileName.endsWith(".epub")) {
                        try {
                            indexBook(file);
                        } catch (Exception e) {
                            log.error("Erro ao indexar: {}", file.getFileName(), e);
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            
            booksFound = (int) bookRepository.count();
            log.info("Varredura concluída! {} livros indexados", booksFound);
            
        } catch (IOException e) {
            throw new FileStorageException("Erro ao escanear biblioteca", e);
        }
        
        return booksFound;
    }
    
    /**
     * Indexa um único livro no banco de dados
     */
    private void indexBook(Path filePath) throws IOException {
        String absolutePath = filePath.toAbsolutePath().toString();
        
        // Verifica se já existe no banco
        if (bookRepository.findByFilePath(absolutePath).isPresent()) {
            log.debug("Livro já indexado: {}", filePath.getFileName());
            return;
        }
        
        String fileName = filePath.getFileName().toString();
        String fileType = getFileExtension(fileName).toUpperCase();
        long fileSize = Files.size(filePath);
        
        Book book = new Book();
        book.setTitle(extractTitleFromFileName(fileName));
        book.setFileName(fileName);
        book.setFilePath(absolutePath);
        book.setFileType(fileType);
        book.setFileSize(fileSize);
        
        bookRepository.save(book);
        log.info("Livro indexado: {}", fileName);
    }
    
    /**
     * Re-escaneia a biblioteca (remove registros de arquivos deletados e adiciona novos)
     */
    public int rescanLibrary() {
        log.info("Iniciando re-scan da biblioteca...");
        
        // Remove livros que não existem mais
        List<Book> allBooks = bookRepository.findAll();
        int removed = 0;
        
        for (Book book : allBooks) {
            if (!Files.exists(Paths.get(book.getFilePath()))) {
                bookRepository.delete(book);
                removed++;
                log.info("Removido (arquivo não existe): {}", book.getFileName());
            }
        }
        
        log.info("{} registros removidos", removed);
        
        // Adiciona novos livros
        return scanLibrary();
    }
    
    public List<BookResponse> getAllBooks() {
        return bookRepository.findAll().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    public List<BookResponse> searchBooks(String query) {
        return bookRepository.findByTitleContainingIgnoreCase(query).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    public BookResponse getBookById(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException("Livro não encontrado com ID: " + id));
        return convertToResponse(book);
    }
    
    public Resource loadBookAsResource(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException("Livro não encontrado com ID: " + id));
        
        try {
            Path filePath = Paths.get(book.getFilePath());
            Resource resource = new UrlResource(filePath.toUri());
            
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new FileStorageException("Arquivo não encontrado ou não pode ser lido: " + book.getFileName());
            }
        } catch (Exception ex) {
            throw new FileStorageException("Erro ao carregar arquivo: " + book.getFileName(), ex);
        }
    }
    
    public void deleteBook(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException("Livro não encontrado com ID: " + id));
        
        try {
            Path filePath = Paths.get(book.getFilePath());
            Files.deleteIfExists(filePath);
            bookRepository.delete(book);
            log.info("Livro deletado: {}", book.getFileName());
        } catch (IOException ex) {
            throw new FileStorageException("Erro ao deletar arquivo: " + book.getFileName(), ex);
        }
    }
    
    private BookResponse convertToResponse(Book book) {
        BookResponse response = new BookResponse();
        response.setId(book.getId());
        response.setTitle(book.getTitle());
        response.setAuthor(book.getAuthor());
        response.setFileName(book.getFileName());
        response.setFileType(book.getFileType());
        response.setFileSize(book.getFileSize());
        response.setUploadedAt(book.getUploadedAt());
        return response;
    }
    
    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return (lastDot == -1) ? "" : fileName.substring(lastDot + 1);
    }
    
    private String extractTitleFromFileName(String fileName) {
        // Remove extensão
        String title = fileName.replaceFirst("[.][^.]+$", "");
        
        // Remove caracteres especiais comuns em nomes de arquivo
        title = title.replaceAll("[_-]", " ");
        
        return title;
    }
}