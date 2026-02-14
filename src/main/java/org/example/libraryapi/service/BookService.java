package org.example.libraryapi.service;

import org.example.libraryapi.dto.BookRequest;
import org.example.libraryapi.dto.BookResponse;
import org.example.libraryapi.exception.NotFoundException;
import org.example.libraryapi.model.Book;
import org.example.libraryapi.model.Category;
import org.example.libraryapi.patterns.BookBuilder;
import org.example.libraryapi.patterns.cache.SimpleCache;
import org.example.libraryapi.repository.BookRepository;
import org.example.libraryapi.repository.CategoryRepository;
import org.example.libraryapi.utils.BookMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BookService {

    private final BookRepository repo;
    private final CategoryRepository categoryRepo;

    // ✅ Singleton cache instance
    private final SimpleCache cache = SimpleCache.getInstance();

    // ✅ Cache key for getAll()
    private static final String ALL_BOOKS_KEY = "ALL_BOOKS";

    public BookService(BookRepository repo, CategoryRepository categoryRepo) {
        this.repo = repo;
        this.categoryRepo = categoryRepo;
    }

    public BookResponse create(BookRequest req) {

        if (req.getCategoryId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId is required");
        }
        if (req.getPrice() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "price is required");
        }
        if (req.getType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "type is required (EBOOK or PRINTED)");
        }

        Book book;

        if ("EBOOK".equalsIgnoreCase(req.getType())) {
            book = BookBuilder.ebook()
                    .title(req.getTitle())
                    .author(req.getAuthor())
                    .isbn(req.getIsbn())
                    .price(req.getPrice())
                    .downloadUrl(req.getDownloadUrl())
                    .fileSizeMb(req.getFileSizeMb())
                    .build();
        } else {
            book = BookBuilder.printed()
                    .title(req.getTitle())
                    .author(req.getAuthor())
                    .isbn(req.getIsbn())
                    .pages(req.getPages())
                    .price(req.getPrice())
                    .coverType(req.getCoverType())
                    .build();
        }

        Category category = categoryRepo.findById(req.getCategoryId())
                .orElseThrow(() -> new NotFoundException("Category not found with id: " + req.getCategoryId()));

        book.setCategory(category);

        Book saved = repo.save(book);

        // ✅ invalidate cache after create
        cache.remove(ALL_BOOKS_KEY);

        return BookMapper.toResponse(saved);
    }

    // ===================== READ ALL (CACHED) =====================
    public List<BookResponse> getAll() {

        // ✅ Return from cache if available
        if (cache.contains(ALL_BOOKS_KEY)) {
            return (List<BookResponse>) cache.get(ALL_BOOKS_KEY);
        }

        // ✅ Otherwise fetch from DB and store in cache
        List<BookResponse> result = repo.findAll().stream()
                .map(BookMapper::toResponse)
                .toList();

        cache.put(ALL_BOOKS_KEY, result);
        return result;
    }

    public BookResponse getById(Long id) {
        Book b = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found with id: " + id));
        return BookMapper.toResponse(b);
    }

    public BookResponse update(Long id, BookRequest req) {

        Book existing = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found with id: " + id));

        if (req.getTitle() != null) existing.setTitle(req.getTitle());
        if (req.getAuthor() != null) existing.setAuthor(req.getAuthor());
        if (req.getIsbn() != null) existing.setIsbn(req.getIsbn());

        if (req.getPrice() != null) {
            existing.setPrice(req.getPrice());
        }

        if (req.getCategoryId() != null) {
            Category category = categoryRepo.findById(req.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Category not found with id: " + req.getCategoryId()));
            existing.setCategory(category);
        }

        if ("EBOOK".equalsIgnoreCase(req.getType())
                && existing instanceof org.example.libraryapi.model.EBook ebook) {

            if (req.getDownloadUrl() != null) ebook.setDownloadUrl(req.getDownloadUrl());
            if (req.getFileSizeMb() != null) ebook.setFileSizeMb(req.getFileSizeMb());
        }

        if ("PRINTED".equalsIgnoreCase(req.getType())
                && existing instanceof org.example.libraryapi.model.PrintedBook printed) {

            if (req.getPages() != null) printed.setPages(req.getPages());
            if (req.getCoverType() != null) printed.setCoverType(req.getCoverType());
        }

        Book saved = repo.save(existing);

        // ✅ invalidate cache after update
        cache.remove(ALL_BOOKS_KEY);

        return BookMapper.toResponse(saved);
    }

    public void delete(Long id) {
        Book b = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found with id: " + id));
        repo.delete(b);

        // ✅ invalidate cache after delete
        cache.remove(ALL_BOOKS_KEY);
    }
}








