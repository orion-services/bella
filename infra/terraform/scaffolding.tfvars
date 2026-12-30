# Student-facing instance for the Scaffolding branch.
# Domain: bella.orion-services.dev
# Apply with a dedicated workspace so this state stays separate from main:
#   terraform workspace select scaffolding || terraform workspace new scaffolding
#   terraform apply -var-file=scaffolding.tfvars

project_name          = "bella"
github_runner_labels  = "bella-scaffolding"
