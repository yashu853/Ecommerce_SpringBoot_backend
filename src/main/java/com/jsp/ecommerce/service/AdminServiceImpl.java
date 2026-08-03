package com.jsp.ecommerce.service;

import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import com.jsp.ecommerce.dto.OrderStatus;
import com.jsp.ecommerce.dto.Status;
import com.jsp.ecommerce.dto.UserDto;
import com.jsp.ecommerce.entity.Admin;
import com.jsp.ecommerce.entity.Orders;
import com.jsp.ecommerce.entity.Product;
import com.jsp.ecommerce.helper.AES;
import com.jsp.ecommerce.helper.EmailSender;
import com.jsp.ecommerce.repository.AdminRepository;
import com.jsp.ecommerce.repository.CustomerRepository;
import com.jsp.ecommerce.repository.MerchantRepository;
import com.jsp.ecommerce.repository.OrderRepository;
import com.jsp.ecommerce.repository.ProductRepository;

import jakarta.servlet.http.HttpSession;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    AdminRepository adminRepository;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    MerchantRepository merchantRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    EmailSender emailSender;

    @Autowired
    OrderRepository orderRepository;

    // ================= REGISTER PAGE =================
    @Override
    public String register(UserDto userDto, Model model) {
        model.addAttribute("userDto", userDto);
        return "admin-register";
    }

    // ================= REGISTER LOGIC =================
    @Override
    public String register(UserDto userDto, BindingResult result, HttpSession session) {

        // Password match validation
        if (!userDto.getPassword().equals(userDto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.confirmPassword",
                    "* Password and Confirm password not matching");
        }

        // Email exists validation
        if (adminRepository.existsByEmail(userDto.getEmail())
                || customerRepository.existsByEmail(userDto.getEmail())
                || merchantRepository.existsByEmail(userDto.getEmail())) {

            result.rejectValue("email", "error.email", "* Email Already Exists");
        }

        // If validation fails
        if (result.hasErrors()) {
            return "admin-register";
        }

        // Generate 6-digit OTP
        int otp = 100000 + new Random().nextInt(900000);

        // Send email
        emailSender.sendEmail(userDto, otp);

        // Store in session
        session.setAttribute("otp", otp);
        session.setAttribute("userDto", userDto);
        session.setAttribute("pass", "OTP Sent Successfully");

        return "redirect:/admin/otp";
    }

    // ================= OTP SUBMIT =================
    @Override
    public String sumbitOtp(int otp, HttpSession session) {

        Integer generatedOtp = (Integer) session.getAttribute("otp");

        if (generatedOtp != null && generatedOtp == otp) {

            UserDto dto = (UserDto) session.getAttribute("userDto");

            Admin admin = new Admin();
            admin.setEmail(dto.getEmail());
            admin.setName(dto.getName());
            admin.setPassword(AES.encrypt(dto.getPassword()));

            adminRepository.save(admin);

            session.setAttribute("pass", "Account Created Successfully");

            session.removeAttribute("otp");
            session.removeAttribute("userDto");

            return "redirect:/";
        } else {
            session.setAttribute("fail", "OTP Mismatch");
            return "redirect:/admin/otp";
        }
    }

    // ================= HOME =================
    @Override
    public String loadHome(HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {
            return "admin-home";
        } else {
            session.setAttribute("fail", "Invalid Session, Please Login First");
            return "redirect:/login";
        }
    }

    // ================= VIEW PRODUCTS =================
    @Override
    public String viewProducts(HttpSession session, Model model) {

        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {

            List<Product> products = productRepository.findAll();

            if (products.isEmpty()) {
                session.setAttribute("fail", "No Products Found");
                return "redirect:/admin/home";
            }

            model.addAttribute("products", products);
            return "admin-products";

        } else {
            session.setAttribute("fail", "Invalid Session, Please Login First");
            return "redirect:/login";
        }
    }

    // ================= APPROVE PRODUCT =================
    @Override
    public String approveProduct(Long id, HttpSession session) {

        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {

            Product product = productRepository.findById(id).orElseThrow();
            product.setStatus(Status.APPROVED);

            productRepository.save(product);

            session.setAttribute("pass", "Product Approved");
            return "redirect:/admin/products";

        } else {
            session.setAttribute("fail", "Invalid Session");
            return "redirect:/login";
        }
    }

    // ================= REJECT PRODUCT PAGE =================
    @Override
    public String rejectProduct(Long id, Model model, HttpSession session) {

        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {
            model.addAttribute("id", id);
            return "reason";
        } else {
            session.setAttribute("fail", "Invalid Session");
            return "redirect:/login";
        }
    }

    // ================= REJECT PRODUCT LOGIC =================
    @Override
    public String rejectProduct(Long id, String reason, HttpSession session) {

        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {

            Product product = productRepository.findById(id).orElseThrow();
            product.setStatus(Status.REJECTED);
            product.setReason(reason);

            productRepository.save(product);

            session.setAttribute("fail", "Product Rejected");
            return "redirect:/admin/products";

        } else {
            session.setAttribute("fail", "Invalid Session");
            return "redirect:/login";
        }
    }

    // ================= VIEW ORDERS =================
    @Override
    public String loadOrders(HttpSession session, Model model) {

        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {

            List<Orders> orders = orderRepository.findAll();

            if (orders.isEmpty()) {
                session.setAttribute("fail", "No Orders Found");
                return "redirect:/admin/home";
            }

            model.addAttribute("orders", orders);
            return "admin-orders";

        } else {
            session.setAttribute("fail", "Invalid Session");
            return "redirect:/login";
        }
    }

    // ================= UPDATE ORDER STATUS =================
    @Override
    public String updateStatus(Long orderId, String status, HttpSession session) {

        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {

            Orders order = orderRepository.findById(orderId).orElseThrow();
            order.setOrderStatus(OrderStatus.valueOf(status));

            orderRepository.save(order);

            session.setAttribute("pass", "Order Status Updated");
            return "redirect:/admin/manage-orders";

        } else {
            session.setAttribute("fail", "Invalid Session");
            return "redirect:/login";
        }
    }

    // ================= DASHBOARD =================
    @Override
    public String loadOverView(HttpSession session, Model model) {

        Admin admin = (Admin) session.getAttribute("admin");

        if (admin != null) {

            int totalOrders = orderRepository.findAll().size();
            int totalMerchants = merchantRepository.findAll().size();
            int totalCustomers = customerRepository.findAll().size();
            int totalProducts = productRepository.findAll().size();

            double totalRevenue = orderRepository.findAll().stream()
                    .filter(order -> order.getOrderStatus() == OrderStatus.DELIVERED)
                    .mapToDouble(Orders::getTotalAmount)
                    .sum();

            model.addAttribute("totalOrders", totalOrders);
            model.addAttribute("totalMerchants", totalMerchants);
            model.addAttribute("totalCustomers", totalCustomers);
            model.addAttribute("totalProducts", totalProducts);
            model.addAttribute("totalRevenue", totalRevenue);

            return "admin-overview";

        } else {
            session.setAttribute("fail", "Invalid Session");
            return "redirect:/login";
        }
    }
}