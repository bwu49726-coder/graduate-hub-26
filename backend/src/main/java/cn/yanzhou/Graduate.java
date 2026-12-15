package cn.yanzhou;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.dao.DataAccessException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.util.*;
import java.io.*;

@SpringBootApplication
@RestControllerAdvice
public class Graduate extends OncePerRequestFilter {
 public static void main(String[] args){SpringApplication.run(Graduate.class,args);}
 static void check(boolean ok,String msg){ if(!ok)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,msg); }
 static void permit(boolean ok){ if(!ok)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"当前账号无此操作权限"); }
 @ExceptionHandler(ResponseStatusException.class)
 ResponseEntity<?> error(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",e.getReason()));}
 @ExceptionHandler({IllegalArgumentException.class,DataAccessException.class,MaxUploadSizeExceededException.class})
 ResponseEntity<?> invalid(Exception e){return ResponseEntity.badRequest().body(Map.of("message",e instanceof MaxUploadSizeExceededException?"单个文件不能超过 12 MB":"请核对格式、长度和重复数据后重试"));}
 protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain next)throws ServletException,IOException{
  res.setHeader("X-Content-Type-Options","nosniff");res.setHeader("X-Frame-Options","DENY");res.setHeader("Referrer-Policy","same-origin");
  if(req.getRequestURI().startsWith("/api/")){
   res.setHeader("Cache-Control","no-store");
   if(!req.getMethod().equals("GET")&&!"1".equals(req.getHeader("X-Yanzhou"))){res.sendError(403);return;}
  }
  next.doFilter(req,res);
 }
}
