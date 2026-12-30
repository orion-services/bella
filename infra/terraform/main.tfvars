# Temporary instance for the main branch, without a custom domain.
# DOMAIN on this host is the Terraform sslip_domain output.
# Apply with a dedicated workspace so this state stays separate from Scaffolding:
#   terraform workspace select main || terraform workspace new main
#   terraform apply -var-file=main.tfvars

project_name          = "bella-main"
github_runner_labels  = "bella-main"
