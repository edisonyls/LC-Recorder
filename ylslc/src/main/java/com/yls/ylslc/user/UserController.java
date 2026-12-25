package com.yls.ylslc.user;

import com.yls.ylslc.config.response.Response;
import com.yls.ylslc.mappers.Mapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping(path = "api/user")
@CrossOrigin(origins = { "https://ylslc.edisonyls.com", "http://localhost:3000" })
public class UserController {
    private final UserService userService;

    private Mapper<UserEntity, UserDto> userMapper;

    @GetMapping("/all")
    public List<UserDto> getUsers() {
        List<UserEntity> users = userService.getUsers();
        return users.stream().map(userMapper::mapTo).collect(Collectors.toList());
    }

    @GetMapping(path = "/{id}")
    public Response getCurrentUserById(@PathVariable("id") UUID id) {
        UserEntity currentUser = userService.getCurrentUser();
        if (!currentUser.getId().equals(id) && currentUser.getRole() != Role.ADMIN) {
            return Response.failed(HttpStatus.FORBIDDEN, "You can only view your own profile!");
        }
        UserEntity userEntity = userService.getCurrentUserById(id);
        UserDto userDto = userMapper.mapTo(userEntity);
        return Response.ok(userDto, "Current user retrieved successfully!");
    }

    @GetMapping
    public Response getCurrentUser() {
        UserEntity userEntity = userService.getCurrentUser();
        UserDto userDto = userMapper.mapTo(userEntity);
        return Response.ok(userDto, "Current user retrieved successfully!");
    }

    // ADMIN only, enforced in SecurityConfig
    @GetMapping(path = "/find/{username}")
    public Response getUserByUsername(@PathVariable("username") String username) {
        Optional<UserEntity> foundUser = userService.findOneByUsername(username);
        return foundUser.map(userEntity -> {
            UserDto userDto = userMapper.mapTo(userEntity);
            return Response.ok(userDto, "User retrieved successfully!");
        }).orElse(
                Response.failed(HttpStatus.NOT_FOUND, "User <" + username + "> doesn't exist!"));
    }

    // ADMIN only, enforced in SecurityConfig
    @DeleteMapping(path = "/{id}")
    public Response deleteUser(@PathVariable("id") UUID id) {
        if (userService.getCurrentUser().getId().equals(id)) {
            return Response.failed(HttpStatus.BAD_REQUEST, "You can't delete yourself!");
        }
        userService.delete(id);
        return Response.ok(null, "User with id <" + id + "> deleted successfully!");
    }

    @PutMapping(path = "/{id}")
    public Response updateUser(
            @PathVariable("id") UUID id,
            @RequestBody UserDto userDto) {
        if (!userService.getCurrentUser().getId().equals(id)) {
            return Response.failed(HttpStatus.FORBIDDEN, "You can only update your own profile!");
        }
        UserEntity userEntity = userMapper.mapFrom(userDto);
        UserEntity updatedUser = userService.updateUser(id, userEntity);
        return Response.ok(userMapper.mapTo(updatedUser),
                "User " + updatedUser.getUsername() + " updated successfully!");
    }

    @PostMapping("/payment/upgrade-admin")
    public Response upgradeToAdmin(UUID userId) {
        UserEntity user = userService.getCurrentUser();
        if (!user.getRole().toString().equals("ADMIN"))
            return Response.failed(HttpStatus.BAD_REQUEST, "This action can only be performed by admin.");
        userService.updateUserRole(userId, "ADMIN");
        return Response.ok("Upgrade user <" + userId + "> to admin!");
    }

    public UserController(UserService userService, Mapper<UserEntity, UserDto> userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }
}
