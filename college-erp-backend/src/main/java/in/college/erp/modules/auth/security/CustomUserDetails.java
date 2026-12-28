package in.college.erp.modules.auth.security;

import in.college.erp.modules.auth.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@AllArgsConstructor
@Builder
public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final UUID publicId;
    private final String username;
    private final String email;
    private final String password;
    private final String firstName;
    private final String lastName;
    private final String status;
    private final Instant lockedUntil;
    private final Long collegeId;
    private final String collegeCode;
    private final String collegeName;
    private final Long departmentId;
    private final String departmentCode;
    private final String departmentName;
    private final Set<String> roleNames;
    private final Set<String> permissionNames;
    private final Collection<? extends GrantedAuthority> authorities;

    public static CustomUserDetails build(User user) {
        Set<GrantedAuthority> authorities = new HashSet<>();
        Set<String> roleNames = new HashSet<>();
        Set<String> permissionNames = new HashSet<>();

        if (user.getRoles() != null) {
            user.getRoles().forEach(role -> {
                roleNames.add(role.getName());
                // Ensure ROLE_ prefix for Spring Security hasRole()
                String roleName = role.getName();
                if (!roleName.startsWith("ROLE_")) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + roleName));
                } else {
                    authorities.add(new SimpleGrantedAuthority(roleName));
                }

                if (role.getPermissions() != null) {
                    role.getPermissions().forEach(permission -> {
                        permissionNames.add(permission.getName());
                        authorities.add(new SimpleGrantedAuthority(permission.getName()));
                    });
                }
            });
        }

        Long collegeId = user.getCollege() != null ? user.getCollege().getId() : null;
        String collegeCode = user.getCollege() != null ? user.getCollege().getCode() : null;
        String collegeName = user.getCollege() != null ? user.getCollege().getName() : null;

        Long departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;
        String departmentCode = user.getDepartment() != null ? user.getDepartment().getCode() : null;
        String departmentName = user.getDepartment() != null ? user.getDepartment().getName() : null;

        return CustomUserDetails.builder()
                .id(user.getId())
                .publicId(user.getPublicId())
                .username(user.getUsername())
                .email(user.getEmail())
                .password(user.getPasswordHash())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .status(user.getStatus())
                .lockedUntil(user.getLockedUntil())
                .collegeId(collegeId)
                .collegeCode(collegeCode)
                .collegeName(collegeName)
                .departmentId(departmentId)
                .departmentCode(departmentCode)
                .departmentName(departmentName)
                .roleNames(roleNames)
                .permissionNames(permissionNames)
                .authorities(authorities)
                .build();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        if (lockedUntil == null) {
            return true;
        }
        return Instant.now().isAfter(lockedUntil);
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return "ACTIVE".equalsIgnoreCase(status);
    }
}
