package com.example.main.controller;

import com.example.main.repository.MovieRepository;
import com.example.main.repository.CommentRepository;
import com.example.main.serviceImpl.MovieServiceImpl;
import com.example.main.serviceImpl.UserServiceImpl;
import com.example.main.model.Comment;
import com.example.main.model.Movie;
import com.example.main.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletResponse;
import javax.transaction.Transactional;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
public class MovieController {
    @Autowired
    private MovieServiceImpl movieService;

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserServiceImpl userService;

    public final Logger log = LoggerFactory.getLogger(this.getClass());

    @GetMapping("/movie/display/{id}")
    @ResponseBody
    public void showImage(@PathVariable("id") Long id, HttpServletResponse response, Optional<Movie> movie)
            throws ServletException, IOException {
        log.info("Id :: " + id);
        movie = movieService.findMovieById(id);
        response.setContentType("movie/jpeg");
        response.getOutputStream().write(movie.get().getImage());
        response.getOutputStream().close();
    }

    @GetMapping("/main")
    public String show(Model map,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size){
        Page<Movie> movie = movieRepository.findAll(PageRequest.of(page, size));
        map.addAttribute("movie", movie);
        return "main";
    }

    @GetMapping("/movie/{id}")
    public String movieDescription(@PathVariable("id") Long id, Model model) {
        Movie movie = movieService.findMovieById(id).orElse(null);
        List<Comment> commentDTOs = movie.getComments().stream()
                .map(Comment::new)
                .collect(Collectors.toList());
        model.addAttribute("movie", movie);
        model.addAttribute("comments", commentDTOs);
        return "movie";
    }

    @PostMapping("/comment/add")
    @ResponseBody
    public ResponseEntity<String> addComment(@RequestParam Long movieId, @RequestParam String text) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            User user = userService.findUserByUsername(username);

            Movie movie = movieService.findMovieById(movieId).orElse(null);
            if (movie == null) {
                return new ResponseEntity<>("Movie not found", HttpStatus.NOT_FOUND);
            }

            Comment comment = new Comment(text, movie, user);
            commentRepository.save(comment);
            return new ResponseEntity<>("Comment added successfully", HttpStatus.OK);
        } catch (Exception e) {
            log.error("Error adding comment", e);
            return new ResponseEntity<>("Error adding comment", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/comment/reply")
    @ResponseBody
    public ResponseEntity<String> addReply(@RequestParam Long parentCommentId, @RequestParam String text) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            User user = userService.findUserByUsername(username);

            Optional<Comment> parentCommentOpt = commentRepository.findById(parentCommentId);
            if (!parentCommentOpt.isPresent()) {
                return new ResponseEntity<>("Parent comment not found", HttpStatus.NOT_FOUND);
            }

            Comment parentComment = parentCommentOpt.get();
            Comment reply = new Comment();
            reply.setText(text);
            reply.setUser(user);
            reply.setMovie(parentComment.getMovie());
            reply.setParentComment(parentComment);

            commentRepository.save(reply);
            return new ResponseEntity<>("Reply added successfully", HttpStatus.OK);
        } catch (Exception e) {
            log.error("Error adding reply", e);
            return new ResponseEntity<>("Error adding reply", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/movie/delete/{id}")
    @ResponseBody
    @Transactional
    public ResponseEntity<String> deleteMovie(@PathVariable Long id) {
        try {
            Optional<Movie> movieOpt = movieService.findMovieById(id);
            if (!movieOpt.isPresent()) {
                return new ResponseEntity<>("Movie not found", HttpStatus.NOT_FOUND);
            }

            movieService.deleteMovieById(id);
            return new ResponseEntity<>("Movie deleted successfully", HttpStatus.OK);
        } catch (Exception e) {
            log.error("Error deleting movie", e);
            return new ResponseEntity<>("Error deleting movie", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/delete-movie")
    @Transactional
    public String deleteMovieForm(@RequestParam(name = "id") Long id) {
        try {
            Optional<Movie> movieOpt = movieService.findMovieById(id);
            if (movieOpt.isPresent()) {
                movieService.deleteMovieById(id);
            }
        } catch (Exception e) {
            log.error("Error deleting movie via admin form", e);
        }
        return "redirect:/all-movies";
    }
}

